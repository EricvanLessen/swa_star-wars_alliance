package de.rwth.matchday.lineup.domain.service;

import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.exception.*;
import de.rwth.matchday.lineup.domain.model.lineup.DoublesPair;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Domain Service - lineup rules that are shared by a manual proposal and by the (AI or fallback) recommendation.
 * Stateless, therefore static.
 */
public final class LineupRules {

    private LineupRules() {
    }

    /**
     * R2 number of players, R3 squad members/available/no duplicates, R5 doubles.
     * R4 (singles in the order of the Mannschaftsmeldung, WO E 4.1) cannot be checked here: player-service has no
     * ranking of the team members yet - the reviewer checks it (four-eyes principle, R6).
     */
    public static void checkComposition(Squad squad, Availability availability, LineupComposition composition) {
        MatchFormat format = squad.format();
        List<PlayerId> singles = composition.singles();
        if (singles.size() != format.playerCount()) {
            throw new WrongNumberOfPlayersException(format, singles.size());
        }
        Set<PlayerId> lineupPlayers = new HashSet<>();
        for (PlayerId playerId : singles) {
            if (!lineupPlayers.add(playerId)) {
                throw new DuplicatePlayerException(playerId);
            }
            if (!squad.contains(playerId)) {
                throw new PlayerNotInSquadException(playerId, squad.teamId());
            }
            if (!availability.isAvailable(playerId)) {
                throw new PlayerNotAvailableException(playerId);
            }
        }
        checkDoubles(format, singles, composition.doubles());
    }

    /**
     * R5: exactly n/2 pairs, every lined up player in exactly one pair (WO E 5.5: no player in more than one pair).
     * SIX_PLAYER (Paarkreuzsystem, WO E 5.2): doubles 1 is free, doubles 2 and 3 are ordered by Platzziffer.
     */
    static void checkDoubles(MatchFormat format, List<PlayerId> singles, List<DoublesPair> doubles) {
        if (doubles.size() != format.doublesCount()) {
            throw new InvalidDoublesException("Es werden genau " + format.doublesCount() + " Doppel benötigt, angegeben wurden " + doubles.size() + ".");
        }
        Set<PlayerId> playersInDoubles = new HashSet<>();
        for (DoublesPair pair : doubles) {
            for (PlayerId playerId : pair.players()) {
                if (!singles.contains(playerId)) {
                    throw new InvalidDoublesException("Der Spieler " + playerId + " spielt Doppel, steht aber nicht in der Aufstellung.");
                }
                if (!playersInDoubles.add(playerId)) {
                    throw new InvalidDoublesException("Der Spieler " + playerId + " ist in mehr als einem Doppel.");
                }
            }
        }
        if (format == MatchFormat.SIX_PLAYER && comparePlatzziffer(singles, doubles.get(1), doubles.get(2)) > 0) {
            throw new InvalidDoublesException("Doppel 2 und 3 müssen nach Platzziffer (Summe der Positionen) geordnet sein: Doppel 2 hat "
                    + platzziffer(singles, doubles.get(1)) + ", Doppel 3 hat " + platzziffer(singles, doubles.get(2)) + ".");
        }
    }

    /**
     * WO E 5.2: lower Platzziffer first; if equal, the pair with the best placed player first.
     */
    static int comparePlatzziffer(List<PlayerId> singles, DoublesPair a, DoublesPair b) {
        int bySum = Integer.compare(platzziffer(singles, a), platzziffer(singles, b));
        return bySum != 0 ? bySum : Integer.compare(bestPosition(singles, a), bestPosition(singles, b));
    }

    /**
     * Platzziffer = sum of the singles positions (1..n) of both players.
     */
    static int platzziffer(List<PlayerId> singles, DoublesPair pair) {
        return singles.indexOf(pair.first()) + 1 + singles.indexOf(pair.second()) + 1;
    }

    private static int bestPosition(List<PlayerId> singles, DoublesPair pair) {
        return Math.min(singles.indexOf(pair.first()), singles.indexOf(pair.second())) + 1;
    }

    /**
     * Checks a ranking (best player first) against the candidates - used to validate untrusted input such as LLM answers.
     */
    public static void checkRanking(MatchFormat format, List<PlayerId> candidates, List<PlayerId> ranking) {
        if (ranking == null || ranking.size() < format.playerCount()) {
            throw new InvalidRankingException("Es werden mindestens " + format.playerCount() + " Spieler benötigt.");
        }
        Set<PlayerId> seen = new HashSet<>();
        for (PlayerId playerId : ranking) {
            if (playerId == null || !candidates.contains(playerId)) {
                throw new InvalidRankingException("Der Spieler " + playerId + " ist kein verfügbarer Spieler der Mannschaft.");
            }
            if (!seen.add(playerId)) {
                throw new InvalidRankingException("Der Spieler " + playerId + " ist mehrfach enthalten.");
            }
        }
    }

    /**
     * Default composition from a ranking: the best n players in ranking order (R4), doubles 1+2, 3+4, 5+6 (R5).
     * The doubles are already ordered by Platzziffer (3, 7, 11).
     */
    public static LineupComposition composeFromRanking(MatchFormat format, List<PlayerId> ranking) {
        if (ranking.size() < format.playerCount()) {
            throw new NotEnoughAvailablePlayersException(format, ranking.size());
        }
        List<PlayerId> singles = List.copyOf(ranking.subList(0, format.playerCount()));
        List<DoublesPair> doubles = new ArrayList<>();
        for (int i = 0; i < singles.size(); i += 2) {
            doubles.add(new DoublesPair(singles.get(i), singles.get(i + 1)));
        }
        return new LineupComposition(singles, doubles);
    }
}
