package de.rwth.matchday.llm.application;

import com.sun.net.httpserver.HttpServer;
import de.rwth.matchday.llm.adapter.out.match.MatchHttpAdapter;
import de.rwth.matchday.llm.application.exception.MatchNotFoundException;
import de.rwth.matchday.llm.application.service.MatchReportService;
import de.rwth.matchday.llm.domain.model.report.MatchReportInput;
import de.rwth.matchday.llm.port.out.LoadMatchReportDataPort;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MatchReportServiceTest {

    @Test
    void generatesReportWithOnlyProvidedFacts() {
        LoadMatchReportDataPort loader = mock(LoadMatchReportDataPort.class);
        UUID matchId = UUID.randomUUID();
        when(loader.load(matchId)).thenReturn(new MatchReportInput("Alemannia", "TTC", LocalDate.of(2026, 11, 12), 6, 4, List.of("Gutes Doppel")));
        MatchReportService service = new MatchReportService((system, user) -> {
            assertThat(user).contains("Alemannia", "Datum: 2026-11-12", "Gewonnene Spiele: 6", "Gutes Doppel");
            assertThat(system).contains("Erfinde keine");
            return "Bericht";
        }, loader);

        assertThat(service.generateFor(matchId).text()).isEqualTo("Bericht");
        assertThatThrownBy(() -> service.generateFor(UUID.randomUUID())).isInstanceOf(MatchNotFoundException.class);
    }

    @Test
    void generatesFromCurrentMatchServiceResponseWithoutInventingADate() throws Exception {
        UUID matchId = UUID.randomUUID();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/matches/" + matchId + "/report-data", exchange -> {
            byte[] body = """
                    {"matchId":"%s","team":"Alemannia","opponent":"TTC","ownGames":6,"opponentGames":4,"highlights":[]}
                    """.formatted(matchId).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var response = exchange.getResponseBody()) {
                response.write(body);
            }
        });
        server.start();
        try {
            var adapter = new MatchHttpAdapter("http://localhost:" + server.getAddress().getPort(), Duration.ofSeconds(2));
            var service = new MatchReportService((system, user) -> {
                assertThat(user).contains("Alemannia", "TTC", "Gewonnene Spiele: 6", "Verlorene Spiele: 4")
                        .doesNotContain("Datum:");
                return "Bericht";
            }, adapter);
            assertThat(service.generateFor(matchId).text()).isEqualTo("Bericht");
        } finally {
            server.stop(0);
        }
    }
}
