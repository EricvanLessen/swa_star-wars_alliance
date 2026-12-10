package de.rwth.matchday.llm.adapter.out.match;

import de.rwth.matchday.llm.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.llm.common.RestClients;
import de.rwth.matchday.llm.domain.model.report.MatchReportInput;
import de.rwth.matchday.llm.port.out.LoadMatchReportDataPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Reads GET /matches/{id}/report-data of match-service (marked "temporary" there).
 */
@Component
public class MatchHttpAdapter implements LoadMatchReportDataPort {
    private final RestClient client;

    // own copy of the published JSON - no shared classes between the services
    record ReportDataResponse(UUID matchId, String team, String opponent, LocalDate date,
                              int ownGames, int opponentGames, List<String> highlights) {
    }

    public MatchHttpAdapter(@Value("${match.service.url}") String baseUrl,
                            @Value("${http.client.read-timeout:10s}") Duration readTimeout) {
        this.client = RestClients.create(baseUrl, Duration.ofSeconds(2), readTimeout);
    }

    @Override
    public MatchReportInput load(UUID matchId) {
        ReportDataResponse data;
        try {
            data = client.get().uri("/matches/{id}/report-data", matchId).retrieve().body(ReportDataResponse.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException("match-service", e);
        }
        if (data == null) {
            return null;
        }
        return new MatchReportInput(data.team(), data.opponent(), data.date(), data.ownGames(), data.opponentGames(), data.highlights());
    }
}
