package de.rwth.matchday.ranking.domain.model.ranking;

/**
 * Value Object - kind of an individual game of a team match (same names as IndividualMatch in match-service).
 */
public enum GameType {
    SINGLE(1, "Einzel"),
    DOUBLE(2, "Doppel");

    private final int playerCount;
    private final String germanName;

    GameType(int playerCount, String germanName) {
        this.playerCount = playerCount;
        this.germanName = germanName;
    }

    /**
     * number of own players taking part in one game
     */
    public int playerCount() {
        return playerCount;
    }

    public String germanName() {
        return germanName;
    }
}
