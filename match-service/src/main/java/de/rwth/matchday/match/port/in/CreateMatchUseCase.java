package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.match.Match;

import java.time.LocalDate;

public interface CreateMatchUseCase {
    public Match create(Match match);
}
