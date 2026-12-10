package de.rwth.matchday.match.domain.model.match;

import java.util.UUID;

/**
 * Value Object
 */
public record Team(UUID teamId) {

    public Team() {
        this(UUID.randomUUID());
    }
    public Team(UUID teamId) {
        this.teamId = teamId;
    }
    public boolean isTeam() {
        return teamId != null;
    }
    public Team(String teamId) {
        this(UUID.fromString(teamId));
    }
    @Override
    public String toString() {
        return teamId.toString();
    }
}
