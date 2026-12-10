package de.rwth.matchday.lineup.domain.model.team;

/**
 * Value Object - league format of a team (same names as in player- and match-service).
 * FOUR_PLAYER: 4 singles positions, 2 doubles. SIX_PLAYER: 6 singles positions, 3 doubles.
 */
public enum MatchFormat {
    FOUR_PLAYER(4),
    SIX_PLAYER(6);

    private final int playerCount;

    MatchFormat(int playerCount) {
        this.playerCount = playerCount;
    }

    public int playerCount() {
        return playerCount;
    }

    public int doublesCount() {
        return playerCount / 2;
    }
}
