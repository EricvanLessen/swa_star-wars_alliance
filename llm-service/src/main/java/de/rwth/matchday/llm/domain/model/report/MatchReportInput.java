package de.rwth.matchday.llm.domain.model.report;

import de.rwth.matchday.llm.domain.model.exception.InvalidMatchReportInputException;

import java.time.LocalDate;
import java.util.List;

/**
 * Value Object: facts of a match the report is written about. Match Service provides them
 * (GET /matches/{id}/report-data) - no Java objects are shared between the contexts.
 */
public record MatchReportInput(String team, String opponent, LocalDate date,
                               int ownGames, int opponentGames, List<String> highlights) {

    public MatchReportInput {
        if (team == null || team.isBlank() || opponent == null || opponent.isBlank()) {
            throw new InvalidMatchReportInputException("Mannschaft und Gegner sind Pflichtangaben.");
        }
        if (ownGames < 0 || opponentGames < 0 || ownGames + opponentGames == 0) {
            throw new InvalidMatchReportInputException("Das Ergebnis muss mindestens ein Spiel enthalten und darf nicht negativ sein.");
        }
        team = team.trim();
        opponent = opponent.trim();
        highlights = highlights == null ? List.of() : highlights;
        if (highlights.stream().anyMatch(highlight -> highlight == null || highlight.isBlank())) {
            throw new InvalidMatchReportInputException("Besondere Ereignisse dürfen nicht leer sein.");
        }
        highlights = List.copyOf(highlights);
    }
}
