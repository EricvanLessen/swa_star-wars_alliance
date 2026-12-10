package de.rwth.matchday.player.application.service;

import de.rwth.matchday.player.application.exception.*;
import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.MatchFormat;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;
import de.rwth.matchday.player.domain.model.team.TeamName;
import de.rwth.matchday.player.port.in.*;
import de.rwth.matchday.player.port.out.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class TeamService implements DeleteTeamUseCase, CreateTeamUseCase, UpdateTeamUseCase, AddTeamMemberUseCase, RemoveTeamMemberUseCase, UpdateTeamMembersUseCase {
    private final LoadTeamPort loadTeamPort;
    private final UpdateTeamPort updateTeamPort;
    private final DeleteTeamPort deleteTeamPort;
    private final LoadPlayerPort loadPlayerPort;
    private final UpdatePlayerPort updatePlayerPort;
    private final TeamCreatedPublisher teamCreatedPublisher;
    /**
     * create a player with given attributes
     *
     * @return the created player
     */
    public Team create(Team team) {

        if(team.hasMembers()){
            Set<PlayerId> playerIds = team.getMembers();
            playerIds.forEach(team::removeMember);
            //TODO check with others whether this is correct behaviour
            updateTeamPort.saveTeam(team);
            updateTeamMembers(new UpdateTeamMembersCommand(team.getId(), playerIds.stream().toList()));
        }else{
            updateTeamPort.saveTeam(team);
        }
        teamCreatedPublisher.publishTeamCreated(team);
        return team;
    }

    /**
     * update Team attributes
     */
    public Team update(UpdateTeamCommand updateTeamCommand) {
        Team team = loadTeam(updateTeamCommand.id());
        //update name of Team
        if (updateTeamCommand.name() != null && !updateTeamCommand.name().isEmpty()) {
            team.changeTeamName(new TeamName(updateTeamCommand.name()));
        }
        updateTeamMembers(new UpdateTeamMembersCommand(team.getId(), updateTeamCommand.members()));
        if(updateTeamCommand.matchFormat() != null && !updateTeamCommand.matchFormat().isEmpty()) {
            team.changeMatchFormat(MatchFormat.valueOf(updateTeamCommand.matchFormat()));
        }
        updateTeamPort.saveTeam(team);
        return team;
    }

    @Override
    public Team deleteTeam(TeamId teamId) {
        //TODO add Team member handling
        return deleteTeamPort.deleteTeam(teamId);
    }
    /**
     * aggressive reassigning of Teammember. Even if Players are in other Teams they simply get overriden
     * @return
     */
    @Override
    public Team addTeamMember(AddTeamMemberCommand addTeamMemberCommand) {
        TeamId teamId = addTeamMemberCommand.teamId();
        PlayerId playerId = addTeamMemberCommand.playerId();

        Team team = loadTeam(teamId);
        if(!team.isActive()){
            throw new TeamIsInactiveException(teamId);
        }
        if(team.isMember(playerId)){
            return team;
        }
        Player p = loadPlayer(playerId);
        if(p.isInActiveTeam(teamId)){
            return team;
        }
        if(p.isInTeam()) {
            //remove current player from old Team
            Team oldTeam = loadTeam(p.getActiveTeamId());
            if(!oldTeam.isActive()){
                throw new TeamIsInactiveException(oldTeam.getId());
            }
            oldTeam.removeMember(playerId);
            updateTeamPort.saveTeam(oldTeam);
        }
        //add player to new Team
        p.changeTeam(teamId);
        updatePlayerPort.savePlayer(p);

        team.addMember(playerId);
        updateTeamPort.saveTeam(team);
        return team;
    }

    /**
     * aggressive reassigning of Teammembers. Even if Players are in other Teams they simply get overriden
     * @return
     */
    @Override
    public Team updateTeamMembers(UpdateTeamMembersCommand updateTeamMembers) {
        Team team = loadTeam(updateTeamMembers.teamId());
        if(!team.isActive()){
            throw new TeamIsInactiveException(team.getId());
        }
        if (updateTeamMembers.members() != null) {
            if (team.hasMembers()) {
                //go over old List of Members
                team.getMembers().forEach(memberId -> {
                    if (updateTeamMembers.members().contains(memberId))
                        return;
                    removeTeamMember(new RemoveTeamMemberCommand(team.getId(), memberId));
                });
            }
            updateTeamMembers.members().forEach(memberId -> {
                addTeamMember(new AddTeamMemberCommand(team.getId(), memberId));
            });
        }
        return team;
    }

    @Override
    public Team removeTeamMember(RemoveTeamMemberCommand removeTeamMemberCommand) {
        //remove from Team
        Player p = loadPlayer(removeTeamMemberCommand.playerId());
        Team team = loadTeam(p.getActiveTeamId());
        if(!team.isActive()){
            throw new TeamIsInactiveException(team.getId());
        }
        if(!team.isMember(p.getId())){
            throw new PlayerNotInTeamException(p.getId(), team.getId());
        }
        p.changeTeam(null);
        updatePlayerPort.savePlayer(p);

        team.removeMember(p.getId());
        updateTeamPort.saveTeam(team);
        return team;
    }

    //helper functions

    private Player loadPlayer(PlayerId playerId){
        Player player = loadPlayerPort.loadPlayer(playerId);
        if(player == null){
            throw new PlayerNotFoundException(playerId);
        }
        return player;
    }
    private Team loadTeam(TeamId teamId){
        Team team = loadTeamPort.loadTeam(teamId);
        if(team == null){
            throw new TeamNotFoundException(teamId);
        }
        return team;
    }
}
