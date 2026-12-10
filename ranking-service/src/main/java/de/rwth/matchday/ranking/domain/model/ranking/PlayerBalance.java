package de.rwth.matchday.ranking.domain.model.ranking;

/**
 * Value Object - the "Bilanz" of one player: won and lost singles and doubles.
 */
public record PlayerBalance(int singlesWins, int singlesLosses, int doublesWins, int doublesLosses) {

    public static final PlayerBalance NONE = new PlayerBalance(0, 0, 0, 0);

    public PlayerBalance {
        if (singlesWins < 0 || singlesLosses < 0 || doublesWins < 0 || doublesLosses < 0) {
            throw new IllegalArgumentException("a balance cannot be negative");
        }
    }

    public PlayerBalance with(GameType type, GameOutcome outcome) {
        boolean won = outcome == GameOutcome.WON;
        return switch (type) {
            case SINGLE -> new PlayerBalance(singlesWins + (won ? 1 : 0), singlesLosses + (won ? 0 : 1), doublesWins, doublesLosses);
            case DOUBLE -> new PlayerBalance(singlesWins, singlesLosses, doublesWins + (won ? 1 : 0), doublesLosses + (won ? 0 : 1));
        };
    }

    public int singlesBalance() {
        return singlesWins - singlesLosses;
    }

    public int doublesBalance() {
        return doublesWins - doublesLosses;
    }
}
