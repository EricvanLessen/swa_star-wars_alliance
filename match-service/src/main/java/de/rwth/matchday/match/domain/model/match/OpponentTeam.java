package de.rwth.matchday.match.domain.model.match;

import de.rwth.matchday.match.domain.model.exception.IllegalNameException;

import java.util.Objects;

public record OpponentTeam(String name) {
    public OpponentTeam {
        Objects.requireNonNull(name, "name must not be null");
        name = name.strip();
        if(name.isEmpty()){
            throw new IllegalNameException();
        }
    }
}
