package de.rwth.matchday.lineup.adapter.out.ranking;

import de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.lineup.common.RestClients;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadPlayerRankingPort;
import de.rwth.matchday.lineup.port.out.LoadPlayersRelativeRatinginTeamsPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.*;

/**
 * (outgoing) Rest Adapter for ranking-service: internal player ranking of a team.
 */
@Component
@ConditionalOnProperty(name = "lineup.ranking.source", havingValue = "ranking-service")
public class RankingServiceClient implements LoadPlayerRankingPort, LoadPlayersRelativeRatinginTeamsPort {
    private final RestClient client;
    public RankingServiceClient(@Value("${ranking.service.url}") String url,
                                @Value("${http.client.connect-timeout:2s}") Duration connectTimeout,
                                @Value("${http.client.read-timeout:10s}") Duration readTimeout) {
        this.client = RestClients.create(url, connectTimeout, readTimeout);
    }

    @Override
    public PlayerRanking loadPlayerRanking(TeamId teamId) {
        try {
            RankingMessages.PlayerRankingBody body = client.get().uri("/rankings/teams/{id}/players", teamId.teamId())
                    .retrieve().body(RankingMessages.PlayerRankingBody.class);
            return body == null ? PlayerRanking.empty(teamId) : body.toRanking(teamId);
        } catch (HttpClientErrorException.NotFound e) {
            return PlayerRanking.empty(teamId);
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException("ranking-service", e);
        }
    }
    //TODO check whether Rankings are the correct thing to pull from ranknig Service or rather ratings are needed
    //TODO need a Aggregated Request so that no iterated request is necessary
    public List<PlayerRanking> loadPlayerRankings(Collection<TeamId> teamIds) {
        List<PlayerRanking> rankingsByTeam = new ArrayList<>(teamIds.size());
        for (TeamId teamId : teamIds) {
          PlayerRanking playerRanking = loadPlayerRanking(teamId);
          rankingsByTeam.add(playerRanking);
        }
        return rankingsByTeam;
    }
}
