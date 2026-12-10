package de.rwth.matchday.ranking.domain.model.ranking;

import de.rwth.matchday.ranking.domain.model.exception.InvalidGamePlayersException;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.service.GameOutcomeRules;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * Value Object - one counted individual game (single or double) of the own team in a confirmed match.
 * Only what the ranking needs is kept: who played and whether the own side won.
 */
public record PlayedGame(GameType type, List<PlayerId> ownPlayers, GameOutcome outcome) {

    public PlayedGame {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(outcome, "outcome must not be null");
        ownPlayers = List.copyOf(ownPlayers);
        if (ownPlayers.size() != type.playerCount()) {
            throw new InvalidGamePlayersException("Ein " + type.germanName() + " wird von genau " + type.playerCount()
                    + " eigenen Spieler(n) gespielt, angegeben wurden " + ownPlayers.size() + ".");
        }
        if (new HashSet<>(ownPlayers).size() != ownPlayers.size()) {
            throw new InvalidGamePlayersException("Ein Doppel braucht zwei verschiedene Spieler, " + ownPlayers.get(0) + " ist doppelt angegeben.");
        }
    }

    /**
     * Factory - the outcome is derived from the set scores ("own:opponent"), it is never taken from the caller.
     */
    public static PlayedGame fromSetScores(GameType type, List<PlayerId> ownPlayers, List<String> setScores) {
        return new PlayedGame(type, ownPlayers, GameOutcomeRules.outcomeOf(setScores));
    }
}
