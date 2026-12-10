package de.rwth.matchday.match.application.service;

import de.rwth.matchday.match.application.exception.*;
import de.rwth.matchday.match.domain.model.individualmatch.*;
import de.rwth.matchday.match.domain.model.match.*;
import de.rwth.matchday.match.port.in.*;
import de.rwth.matchday.match.port.out.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * Application Service
 */
@Service
@RequiredArgsConstructor
public class MatchService implements CreateMatchUseCase, DeleteMatchUseCase, UpdateMatchUseCase, CancelMatchUseCase, WalkoverMatchUseCase, UpdateIndividualMatchUseCase, SetScoresUseCase, AddIndividualMatchUseCase, GetReportDataUseCase, ConfirmMatchResultUseCase,  FinalizeMatchUseCase {
    private final LoadMatchPort loadMatchPort;
    private final UpdateMatchPort updateMatchPort;
    private final DeleteMatchPort deleteMatchPort;
    private final PlayerPort playerPort;
    private final MatchCreatedPublisher matchCreatedPublisher;
    private final MatchResultConfirmedPublisher matchResultConfirmedPublisher;
    private final FinalMatchResultChangedPublisher finalMatchResultChangedPublisher;
    @Override
    public Match create(Match match) {
        Team teamId = match.getTeam();
        PlayerPort.Team team = playerPort.getTeam(teamId);
        if (team == null) {
            throw new TeamNotFoundException(teamId);
        }
        if (match.getMatchFormat() == null) {
            match.setMatchFormat(MatchFormat.valueOf(team.matchFormat()));
        } else {
            if (match.getMatchFormat() != MatchFormat.valueOf(team.matchFormat())) {
                throw new MatchFormatMissMatchException(match.getMatchFormat(), MatchFormat.valueOf(team.matchFormat()));
            }
        }
        updateMatchPort.saveMatch(match);

        matchCreatedPublisher.publishMatchCreated(match);
        return match;
    }

    @Override
    public Match deleteMatch(MatchId matchId) {
        //TODO check what to do when deleting I dont think this is that easy and unconcerning
        Match match = loadMatchPort.loadMatch(matchId);
        match = deleteMatchPort.deleteMatch(matchId);
        return match;
    }

    @Override
    public Match update(UpdateMatchCommand updateMatchCommand) {
        Match match = loadMatchPort.loadMatch(updateMatchCommand.id());
        if (updateMatchCommand.opponentTeamName() != null) {
            match.editOpponentTeamName(new OpponentTeam(updateMatchCommand.opponentTeamName()));
        }
        if (updateMatchCommand.team() != null) {
            match.changePlayingTeam(updateMatchCommand.team());
        }
        if (updateMatchCommand.venue() != null) {
            match.changeVenue(Venue.valueOf(updateMatchCommand.venue()));
        }
        if (updateMatchCommand.matchStatus() != null) {
            MatchStatus matchStatus = MatchStatus.valueOf(updateMatchCommand.matchStatus());
            if (matchStatus == MatchStatus.CANCELLED) {
                match.cancelMatch();
            } else if (matchStatus == MatchStatus.WALKOVER) {
                match.triggerWalkover(MatchResult.valueOf(updateMatchCommand.matchResult()));
            } else if (matchStatus == MatchStatus.SCHEDULED) {
                match.resetMatchStatus();
            }
            throw new MatchStatusIllegalChangeRequestException(matchStatus);
        }
        if (updateMatchCommand.matches() != null) {
            for (UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand updateIndividualMatchCommand : updateMatchCommand.matches()) {
                if (updateIndividualMatchCommand.individualMatchId() != null) {
                    updateIndividualMatchHelper(match, updateIndividualMatchCommand);
                } else {
                    IndividualMatch individualMatch = new IndividualMatch(MatchType.valueOf(updateIndividualMatchCommand.type()), updateIndividualMatchCommand.ownPlayers(), updateIndividualMatchCommand.opponents(), updateIndividualMatchCommand.scores());
                    match.addMatch(individualMatch);
                }
            }
        }
        updateMatchPort.saveMatch(match);
        return match;
    }

    public Match cancelMatch(MatchId matchId) {
        Match match = loadMatchPort.loadMatch(matchId);
        match.cancelMatch();
        updateMatchPort.saveMatch(match);
        return match;
    }

    public Match walkoverMatch(MatchId matchId, MatchResult matchResult) {
        Match match = loadMatchPort.loadMatch(matchId);
        match.triggerWalkover(matchResult);
        updateMatchPort.saveMatch(match);
        return match;
    }

    @Override
    public Match confirmResult(MatchId matchId) {
        Match match = loadMatchPort.loadMatch(matchId);
        match.confirmResult();
        updateMatchPort.saveMatch(match);

        matchResultConfirmedPublisher.publishMatchResultConfirmed(match);
        return match;
    }

    public Match updateIndividualMatch(MatchId matchId, UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand individualMatchCommand) {
        Match match = loadMatchPort.loadMatch(matchId);
        updateIndividualMatchHelper(match, individualMatchCommand);
        updateMatchPort.saveMatch(match);
        return match;
    }

    private Match updateIndividualMatchHelper(Match match, UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand individualMatchCommand) {
        IndividualMatch individualMatch = match.getIndividualMatch(individualMatchCommand.individualMatchId());
        if (individualMatchCommand.slot() != null) {
            individualMatch.changeSlot(individualMatchCommand.slot());
        }
        if (individualMatchCommand.type() != null && individualMatch.getType() != MatchType.valueOf(individualMatchCommand.type())) {
            throw new MatchTypeValueChangeRequestException(MatchType.valueOf(individualMatchCommand.type()), individualMatch.getType());
        }
        if (individualMatchCommand.ownPlayers() != null) {
            PlayerPort.Team team = playerPort.getTeam(match.getTeam());
            List<Player> playersOutOfTeam = individualMatchCommand.ownPlayers().stream().filter(p -> team.members().contains(p)).toList();
            if(!playersOutOfTeam.isEmpty()){
                throw new PlayersOutOfTeamException(playersOutOfTeam);
            }
            individualMatch.setOwnPlayers(individualMatchCommand.ownPlayers());
        }
        if (individualMatchCommand.scores() != null) {
            individualMatch.setFinalScores(individualMatchCommand.scores());
        }
        return match;
    }

    public IndividualMatch addIndividualMatch(MatchId matchId, IndividualMatch individualMatch) {
        Match match = loadMatchPort.loadMatch(matchId);
        match.addMatch(individualMatch);
        updateMatchPort.saveMatch(match);
        return individualMatch;
    }

    @Override
    public Match setScores(SetScoresCommand setScoresCommand) {
        Match match = loadMatchPort.loadMatch(setScoresCommand.matchId());
        IndividualMatch individualMatch = match.getIndividualMatch(setScoresCommand.individualMatchId());
        individualMatch.setFinalScores(setScoresCommand.setScores());
        updateMatchPort.saveMatch(match);
        return match;
    }
    //TODO temporary
    @Override
    public ReportData getReportData(MatchId matchId) {
        Match match = loadMatchPort.loadMatch(matchId);
        PlayerPort.Team team = playerPort.getTeam(match.getTeam());
        if(team == null){
            throw new TeamNotFoundException(match.getTeam());
        }
        return new ReportData(match.getId(), team.name(), match.getOpponentTeam(), match.getWins(), match.getLosses(), List.of());
    }


    @Override
    public Match finalizeMatch(FinalizeMatchCommand finalizeMatchCommand) {
        Match match;
        MatchId matchId = new MatchId(finalizeMatchCommand.id());
        //check whether Match already exists

        try{
            match = loadMatchPort.loadMatch(matchId);

            UpdateMatchCommand updateMatchCommand= new UpdateMatchCommand(
                    new MatchId(finalizeMatchCommand.id()),
                    finalizeMatchCommand.opponentTeamName(),
                    new Team(finalizeMatchCommand.team()),
                    finalizeMatchCommand.venue(),
                    finalizeMatchCommand.matchStatus(),
                    finalizeMatchCommand.matchResult(),
                    finalizeMatchCommand.matches().stream().map( finalizeIndividualMatchCommand -> new UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand(
                            new IndividualMatchId(finalizeIndividualMatchCommand.individualMatchId()),
                            finalizeIndividualMatchCommand.slot(),
                            finalizeIndividualMatchCommand.type(),
                            finalizeIndividualMatchCommand.ownPlayers().stream().map(Player::new).toList(),
                            finalizeIndividualMatchCommand.opponents().stream().map(OpponentPlayer::new).toList(),
                            finalizeIndividualMatchCommand.scores()
                    )).toList());
            update(updateMatchCommand); //first update the values according to the finalize command

        } catch(MatchNotFoundException e){
            match = new Match(
                    new MatchId(finalizeMatchCommand.id()),
                    new OpponentTeam(finalizeMatchCommand.opponentTeamName()),
                    new Team(finalizeMatchCommand.team()),
                    Venue.valueOf(finalizeMatchCommand.venue()),
                    finalizeMatchCommand.matches().stream().map(finalizeIndividualMatchCommand -> new IndividualMatch(
                            new IndividualMatchId(finalizeIndividualMatchCommand.individualMatchId()),
                            MatchType.valueOf(finalizeIndividualMatchCommand.type()),
                            finalizeIndividualMatchCommand.ownPlayers().stream().map(Player::new).toList(),
                            finalizeIndividualMatchCommand.opponents().stream().map(OpponentPlayer::new).toList(),
                            finalizeIndividualMatchCommand.slot(),
                            finalizeIndividualMatchCommand.scores()
                    )).toList(),
                    MatchFormat.valueOf(finalizeMatchCommand.matchFormat()));
        }
        if(!match.confirmResult()) {
            matchResultConfirmedPublisher.publishMatchResultConfirmed(match);
        }else{
            Match oldMatch = loadMatchPort.loadMatch(matchId);
            finalMatchResultChangedPublisher.publishFinalMatchResultChanged(new FinalMatchResultChangedPublisher.MatchResultChangedInfo(oldMatch, match));
        }; //this Match has to be finished and needs to be confirmed!
        updateMatchPort.saveMatch(match);

        return match;
    }
}
