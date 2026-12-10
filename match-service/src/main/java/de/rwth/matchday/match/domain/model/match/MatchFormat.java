package de.rwth.matchday.match.domain.model.match;

import de.rwth.matchday.match.domain.model.exception.InvalidMatchResultException;

public enum MatchFormat {
    FOUR_PLAYER(10, 2),
    SIX_PLAYER(18, 3);

    private final int maxIndividualMatches;
    private final int amountOfDoubles;
    private final int winsNeeded;
    private final int draw;

    MatchFormat(int maxIndividualMatches, int amountOfDoubles) {
        this.maxIndividualMatches = maxIndividualMatches;
        this.amountOfDoubles = amountOfDoubles;
        this.winsNeeded = this.maxIndividualMatches / 2 + 1;
        this.draw = this.maxIndividualMatches / 2;
    }

    public boolean isDecided(int wins, int losses) {
        if(wins>winsNeeded || losses>winsNeeded){
            throw new InvalidMatchResultException(wins, losses, winsNeeded);
        }
        return wins == winsNeeded || losses == winsNeeded || (losses == wins && losses == draw);
    }

    public MatchResult DidOurTeamWin(int wins, int losses) {
        if(!isDecided(wins, losses)){
            return MatchResult.PENDING;
        }
        if(wins == winsNeeded){
            return MatchResult.OWN_WIN;
        }
        //by process of elimination Match must be won by opponent
        return MatchResult.OPPONENT_WIN;
    }
    public int maxIndividualMatches() { return maxIndividualMatches; }
    public int amountOfDoubles() { return amountOfDoubles; }
}