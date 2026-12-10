package de.rwth.matchday.ranking.domain.service;

import de.rwth.matchday.ranking.domain.model.exception.UndecidedGameException;
import de.rwth.matchday.ranking.domain.model.ranking.GameOutcome;
import de.rwth.matchday.ranking.domain.model.ranking.SetScore;

import java.util.List;

/**
 * Domain Service - derives the outcome of an individual game from its set scores.
 * Stateless, therefore static.
 */
public final class GameOutcomeRules {

    // WO: every individual game of a team match is played over three winning sets (best of five)
    private static final int WINNING_SETS = 3;

    private GameOutcomeRules() {
    }

    /**
     * The side that won three sets won the game. More sets after that or a game that ended before are rejected.
     *
     * @param setScores "own:opponent" per set, e.g. ["11:8", "9:11", "11:7", "11:5"]
     */
    public static GameOutcome outcomeOf(List<String> setScores) {
        if (setScores == null || setScores.isEmpty()) {
            throw new UndecidedGameException("Es wurde kein Satz angegeben.");
        }
        int ownSets = 0;
        int opponentSets = 0;
        for (String setScore : setScores) {
            if (ownSets == WINNING_SETS || opponentSets == WINNING_SETS) {
                throw new UndecidedGameException("Satz " + setScore + " wurde nach dem Ende des Spiels (" + ownSets + ":"
                        + opponentSets + ") angegeben.");
            }
            if (SetScore.parse(setScore).wonByOwnSide()) {
                ownSets++;
            } else {
                opponentSets++;
            }
        }
        if (ownSets < WINNING_SETS && opponentSets < WINNING_SETS) {
            throw new UndecidedGameException("Das Spiel endete " + ownSets + ":" + opponentSets + " - keine Seite hat "
                    + WINNING_SETS + " Sätze gewonnen.");
        }
        return ownSets == WINNING_SETS ? GameOutcome.WON : GameOutcome.LOST;
    }
}
