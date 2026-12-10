package de.rwth.matchday.match.domain.model.match;

import de.rwth.matchday.match.domain.model.exception.*;
import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatchId;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * Aggregate/Entity representing a Match
 */
@Getter
public class Match {
    private final MatchId id;
    private MatchStatus status;
    private OpponentTeam opponentTeam;
    //private final LocalDate date;
    private Team team;
    private Venue venue;
    private final List<IndividualMatch> matches;
    private MatchFormat matchFormat;
    @Getter(AccessLevel.NONE)
    private MatchResult matchResult;

    // create directly from Web interface... should never be used by backend
    public Match(OpponentTeam opponentTeam, Team team, MatchFormat format, Venue venue) {
        this.id = new MatchId();
        this.status = MatchStatus.SCHEDULED;
        this.team = team;
        this.venue = venue;
        this.matches = new ArrayList<>(format.maxIndividualMatches());
        //this.date = date;
        this.opponentTeam = opponentTeam;
        this.matchResult = MatchResult.PENDING;
        this.matchFormat = format;
    }

    //create a Match without any known Participants a Placeholder possibly from Calendar Service if needed
    public Match(MatchId id, OpponentTeam opponentTeam, Team team, Venue venue, MatchFormat matchFormat) {
        this.id = id;
        this.status = MatchStatus.SCHEDULED;
        this.matchResult = MatchResult.PENDING;
        this.team = team;
        this.venue = venue;
        this.matches = new ArrayList<>(matchFormat.maxIndividualMatches());
        //this.date = date;
        this.opponentTeam = opponentTeam;
        this.matchFormat = matchFormat;
    }

    //create a Match with known own Participants... performed before Match Startet as a placeholder... we don know the enemy Team
    public Match(MatchId id, OpponentTeam opponentTeam, Team team, Venue venue, List<IndividualMatch> matches, MatchFormat matchFormat) {
        this(id, opponentTeam, team, venue, matchFormat);
        addAllMatches(matches);
    }

    //load from Database no checks needed
    public Match(MatchId id, MatchStatus status, OpponentTeam opponentTeam, Team team, Venue venue, List<IndividualMatch> matches, MatchFormat matchFormat, MatchResult matchResult) {
        this.id = id;
        this.status = status;
        this.team = team;
        this.venue = venue;
        this.matches = new ArrayList<>(matchFormat.maxIndividualMatches());
        //this.date = date;
        this.opponentTeam = opponentTeam;
        this.matchFormat = matchFormat;
        this.addAllMatches(matches);
        this.matchResult = matchResult;
    }

    public void triggerWalkover(MatchResult matchResult) {
        if (matchResult != MatchResult.OWN_WIN && matchResult != MatchResult.OPPONENT_WIN) {
            throw new MatchWalkoverResultViolation(matchResult);
        }
        this.status = MatchStatus.WALKOVER;
        this.matchResult = matchResult;
    }

    public void addMatch(IndividualMatch individualMatch) {
        if (this.matches.size() == matchFormat.maxIndividualMatches()) {
            throw new TooManyIndividualMatchesException(matchFormat.maxIndividualMatches(), matches.size() + 1);
        }
        individualMatch.changeSlot((short) this.matches.size());
        if (this.matches.size() < matchFormat.amountOfDoubles()) {
            if (individualMatch.getType() != MatchType.DOUBLE) {
                throw new NotEnoughDoublesException(matchFormat.amountOfDoubles(), this.matches.size());
            }
        } else {
            if (individualMatch.getType() != MatchType.SINGLE) {
                throw new NotEnoughSinglesException(matchFormat.amountOfDoubles(), individualMatch.getSlot());
            }
        }
        this.matches.add(individualMatch);
    }

    public void setMatchFormat(MatchFormat matchFormat) {
        if (this.matchFormat != null) {
            throw new MatchFormatAlreadySetException();
        }
        this.matchFormat = matchFormat;
    }

    public void resetMatchStatus() {
        this.status = MatchStatus.SCHEDULED;
    }

    public void addAllMatches(List<IndividualMatch> matches) {
        for (IndividualMatch match : matches) {
            addMatch(match);
        }
    }

    public void cancelMatch() {
        this.status = MatchStatus.CANCELLED;
    }

    public void editOpponentTeamName(OpponentTeam opponentTeam) {
        this.opponentTeam = opponentTeam;
    }

    //TODO discuss whether the own Team playing should be changeable in a Match? isn't this immutable?
    public void changePlayingTeam(Team team) {
        this.team = team;
    }

    public void changeVenue(Venue venue) {
        this.venue = venue;
    }

    public void setIndividualMatches(List<IndividualMatch> individualMatches) {
        matches.clear();
        matches.addAll(individualMatches);
    }

    public MatchResult didOurTeamWin() {
        if (this.status == MatchStatus.WALKOVER) {
            return matchResult;
        }
        if (this.status == MatchStatus.CANCELLED) {
            throw new MatchIsCancelledException();
        }
        int wins = 0;
        int losses = 0;
        for (IndividualMatch individualMatch : matches) {
            if (individualMatch.didOurTeamWin()) {
                wins++;
            } else {
                losses++;
            }
        }
        this.matchResult = matchFormat.DidOurTeamWin(wins, losses);
        if (matchResult == MatchResult.PENDING) {
            this.status = MatchStatus.IN_PROGRESS;
        } else {
            this.status = MatchStatus.COMPLETED;
        }
        return this.matchResult;
    }

    /**
     * the result can only be confirmed once it is decided (walkover or enough individual matches won)
     *
     * @return did the final result changed? (Pending to OWN_WIN/DRAW/OPPONENT_WIN returns false, because it is no final result that changed)
     */
    public boolean confirmResult() {
        MatchResult oldMatchResult = this.matchResult;
        didOurTeamWin();
        if (this.matchResult == MatchResult.PENDING) {
            throw new MatchResultNotDecidedException();
        }
        return oldMatchResult != this.matchResult && oldMatchResult != MatchResult.PENDING;
    }

    public int getWins() {
        int wins = 0;
        for (IndividualMatch match : matches) {
            if (match.didOurTeamWin()) {
                wins++;
            }
        }
        return wins;
    }

    public int getLosses() {
        int losses = 0;
        for (IndividualMatch match : matches) {
            if (!match.didOurTeamWin()) {
                losses++;
            }
        }
        return losses;
    }

    public IndividualMatch getIndividualMatch(IndividualMatchId individualMatchId) {
        return matches.stream()
                .filter(m -> m.getId().equals(individualMatchId))
                .findFirst().orElse(null);
    }
}
