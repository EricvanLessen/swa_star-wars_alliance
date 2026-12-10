package de.rwth.matchday.match.domain.model.individualmatch;

public enum MatchType {
    SINGLE(1), DOUBLE(2);

    private final int playersPerSide;
    MatchType(int n) { this.playersPerSide = n; }
    public static MatchType fromPlayerPerSide(int playersPerSide) {
        for (MatchType matchType : MatchType.values()) {
            if (matchType.playersPerSide == playersPerSide) { return matchType; }
        }
        throw new IllegalArgumentException("Es gibt kein Individuelles Match Typ mit " + playersPerSide + " Spielern");
    }
    public int playersPerSide() { return playersPerSide; }
}