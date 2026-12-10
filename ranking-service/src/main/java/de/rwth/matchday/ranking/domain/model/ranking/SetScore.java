package de.rwth.matchday.ranking.domain.model.ranking;

import de.rwth.matchday.ranking.domain.model.exception.InvalidSetScoreException;

/**
 * Value Object - points of one finished set, own points first (same format and rules as SetScore in match-service).
 */
public record SetScore(int ownPoints, int opponentPoints) {
    private static final int POINTS_TO_WIN = 11;
    private static final int MIN_LEAD = 2;

    public SetScore {
        int winnerPoints = Math.max(ownPoints, opponentPoints);
        int loserPoints = Math.min(ownPoints, opponentPoints);
        boolean regularWin = winnerPoints == POINTS_TO_WIN && winnerPoints - loserPoints >= MIN_LEAD;
        // after 10:10 the set goes on until one side leads by exactly two points (12:10, 13:11, ...)
        boolean extendedWin = winnerPoints > POINTS_TO_WIN && winnerPoints - loserPoints == MIN_LEAD;
        if (loserPoints < 0 || (!regularWin && !extendedWin)) {
            throw new InvalidSetScoreException(ownPoints + ":" + opponentPoints);
        }
    }

    /**
     * @param value "own:opponent", e.g. "11:8"
     */
    public static SetScore parse(String value) {
        if (value == null) {
            throw new InvalidSetScoreException("null");
        }
        String[] parts = value.strip().split(":");
        if (parts.length != 2) {
            throw new InvalidSetScoreException(value);
        }
        try {
            return new SetScore(Integer.parseInt(parts[0].strip()), Integer.parseInt(parts[1].strip()));
        } catch (NumberFormatException e) {
            throw new InvalidSetScoreException(value);
        }
    }

    public boolean wonByOwnSide() {
        return ownPoints > opponentPoints;
    }

    @Override
    public String toString() {
        return ownPoints + ":" + opponentPoints;
    }
}
