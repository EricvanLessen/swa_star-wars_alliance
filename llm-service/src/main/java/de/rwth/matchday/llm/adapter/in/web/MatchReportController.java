package de.rwth.matchday.llm.adapter.in.web;

import de.rwth.matchday.llm.domain.model.exception.InvalidMatchReportInputException;
import de.rwth.matchday.llm.domain.model.report.MatchReport;
import de.rwth.matchday.llm.domain.model.report.MatchReportInput;
import de.rwth.matchday.llm.port.in.GenerateMatchReportUseCase;
import de.rwth.matchday.llm.port.in.GenerateReportFromMatchUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/llm/match-reports")
@RequiredArgsConstructor
public class MatchReportController {
    private final GenerateMatchReportUseCase generateMatchReportUseCase;
    private final GenerateReportFromMatchUseCase generateReportFromMatchUseCase;

    @PostMapping
    public MatchReportResponse generate(@RequestBody MatchReportRequest request) {
        if (request.date() == null) {
            throw new InvalidMatchReportInputException("Das Datum ist eine Pflichtangabe.");
        }
        MatchReportInput input = new MatchReportInput(request.team(), request.opponent(), request.date(),
                request.ownGames(), request.opponentGames(), request.highlights());
        return MatchReportResponse.from(generateMatchReportUseCase.generate(input));
    }

    @PostMapping("/from-match/{matchId}")
    public MatchReportResponse generateFromMatch(@PathVariable UUID matchId) {
        return MatchReportResponse.from(generateReportFromMatchUseCase.generateFor(matchId));
    }

    public record MatchReportRequest(String team, String opponent, LocalDate date,
                                     int ownGames, int opponentGames, List<String> highlights) {
    }

    public record MatchReportResponse(String text) {
        static MatchReportResponse from(MatchReport report) {
            return new MatchReportResponse(report.text());
        }
    }
}
