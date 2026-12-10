package de.rwth.matchday.player.application.service;

import de.rwth.matchday.player.application.exception.PlayerIsInactiveException;
import de.rwth.matchday.player.application.exception.PlayerNotFoundException;
import de.rwth.matchday.player.application.exception.PlayerNotInTeamException;
import de.rwth.matchday.player.application.exception.TeamIsInactiveException;
import de.rwth.matchday.player.domain.model.*;
import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.player.PlayerName;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;
import de.rwth.matchday.player.port.in.*;
import de.rwth.matchday.player.port.out.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application Service - Application Layer
 * this class orchestrate the service
 */
@Service
@RequiredArgsConstructor
public class PlayerService implements CreatePlayerUseCase,PlayerEligibleForUseCase, UpdatePlayerUseCase, DeletePlayerUseCase  {

    private final LoadPlayerPort loadPlayerPort;
    private final UpdatePlayerPort updatePlayerPort;
    private final AvailabilityPort availabilityPort;
    private final DeletePlayerPort deletePlayerPort;
    private final LoadTeamPort loadTeamPort;
    private final UpdateTeamPort updateTeamPort;
    private final AddTeamMemberUseCase addTeamMemberUseCase;
    private final RemoveTeamMemberUseCase removeTeamMemberUseCase;
    private final PlayerCreatedPublisher playerCreatedPublisher;

    /**
     * create a player with given attributes
     * @return the created player
     */
    public Player create(Player player) {
        if(player.isInTeam()){
            TeamId teamId = player.getActiveTeamId();
            player.removeFromTeam();
            updatePlayerPort.savePlayer(player);
            player.changeTeam(teamId);
            addTeamMemberUseCase.addTeamMember(new AddTeamMemberUseCase.AddTeamMemberCommand(teamId, player.getId()));
        }else{
            updatePlayerPort.savePlayer(player);
        }
        playerCreatedPublisher.publishPlayerCreated(player);
        return player;
    }
    public Player update(UpdatePlayerCommand updatePlayerCommand) {
        Player p = loadPlayer(updatePlayerCommand.id());

        if (updatePlayerCommand.name() != null && !updatePlayerCommand.name().isEmpty()) {
            p.changeName(new PlayerName(updatePlayerCommand.name()));
        }
        if(updatePlayerCommand.active() != null && updatePlayerCommand.active() != p.isActive()){
            p.toggleActive();
            if(!p.isActive()){
                //Todo check whether this is  rather an Exception or I simply remove the player from Team
                removeTeamMemberUseCase.removeTeamMember(new RemoveTeamMemberUseCase.RemoveTeamMemberCommand(p.getActiveTeamId(), p.getId()));
                p.removeFromTeam();
            }
        }
        if(updatePlayerCommand.teamId().isTeam()){
            if(!p.isActive()){
                throw new PlayerIsInactiveException(p.getId());
            }
            p.changeTeam(updatePlayerCommand.teamId());
            addTeamMemberUseCase.addTeamMember(new AddTeamMemberUseCase.AddTeamMemberCommand(updatePlayerCommand.teamId(), updatePlayerCommand.id()));
        }

        updatePlayerPort.savePlayer(p);
        return p;
    }
    /**
     * get all members eligible for match with given matchId
     * @param matchId the matchId of the match that all eligible members are requested of
     * @return list of eligible members - empty if match does not exist
     */
    // TODO this function belongs to the domain service - Business operation: only active members who explicitly opted in are eligible.
    public List<Player> eligibleFor(MatchId matchId) {
        //if (matchId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid match ID");
        List<PlayerId> responses = availabilityPort.getAvailablePlayersForMatch(matchId);
        //TODO add that this list is filtered by Teams...
        return loadPlayerPort.loadPlayers().values().stream().filter(Player::isActive).filter(p -> responses.contains(p.getId())).toList();
    }

    @Override
    public Player deletePlayer(PlayerId id) {
        //TODO add TeamId handling
        Player p = loadPlayer(id);
        if(p.isInTeam()){
            Team team = loadTeamPort.loadTeam(p.getActiveTeamId());
            team.removeMember(p.getId());
            updateTeamPort.saveTeam(team);
        }
        return deletePlayerPort.deletePlayer(id);
    }
    //helper functions
    
    public Player loadPlayer(PlayerId playerId){
        Player player = loadPlayerPort.loadPlayer(playerId);
        if(player == null){
            throw new PlayerNotFoundException(playerId);
        }
        return player;
    }
}
