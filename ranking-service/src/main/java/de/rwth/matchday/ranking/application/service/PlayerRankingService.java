package de.rwth.matchday.ranking.application.service;

import de.rwth.matchday.ranking.domain.model.ranking.PlayedGame;
import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;
import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.port.in.GetPlayerRankingQuery;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase;
import de.rwth.matchday.ranking.port.out.LoadPlayerRankingPort;
import de.rwth.matchday.ranking.port.out.PublishRankingEventPort;
import de.rwth.matchday.ranking.port.out.SavePlayerRankingPort;
import de.rwth.matchday.ranking.port.out.SaveResultPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application Service - use case "Update ranking" (choreography: reacts to a confirmed match result,
 * publishes PlayerRankingUpdated for lineup-service). The ranking rules live in the domain.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerRankingService implements RecordMatchResultUseCase, GetPlayerRankingQuery {
    private final LoadPlayerRankingPort loadPlayerRankingPort;
    private final SavePlayerRankingPort savePlayerRankingPort;
    private final SaveResultPort saveResultPort;
    private final PublishRankingEventPort publishRankingEventPort;

    /**
     * synchronized: Kafka listener and REST may record results of the same team at the same time
     * (load - change - save on the in-memory repository)
     */
    @Override
    public synchronized TeamPlayerRanking recordMatchResult(RecordMatchResultCommand command) {
        // everything is checked before anything is stored - an invalid result is rejected as a whole
        List<PlayedGame> games = command.games().stream()
                .map(game -> PlayedGame.fromSetScores(game.type(), game.ownPlayers(), game.setScores()))
                .toList();
        ConfirmedResult teamResult = command.result() == null ? null
                : new ConfirmedResult(command.matchId(), command.season(), command.teamId(), command.result());

        TeamPlayerRanking ranking = loadOrEmpty(command.teamId());
        boolean changed = ranking.recordMatch(command.matchId(), games);
        savePlayerRankingPort.savePlayerRanking(ranking);
        if (teamResult != null) {
            saveResultPort.saveResult(teamResult);
        }
        if (changed) {
            // published after the state change was stored; without a database there is no transactional outbox yet
            publishRankingEventPort.publishPlayerRankingUpdated(new PlayerRankingUpdated(ranking.getTeamId(),
                    command.matchId(), ranking.getRanking(), ranking.getUpdatedAt()));
        } else {
            log.info("Result of match {} does not change the ranking of team {} - no event", command.matchId(), command.teamId());
        }
        return ranking;
    }

    @Override
    public TeamPlayerRanking getPlayerRanking(TeamId teamId) {
        return loadOrEmpty(teamId);
    }

    private TeamPlayerRanking loadOrEmpty(TeamId teamId) {
        TeamPlayerRanking ranking = loadPlayerRankingPort.loadPlayerRanking(teamId);
        return ranking == null ? TeamPlayerRanking.empty(teamId) : ranking;
    }
}
