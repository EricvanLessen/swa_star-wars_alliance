package de.rwth.matchday.llm.domain.model.advice;

/**
 * Value Object: place in the internal ranking (ranking-service) and Bilanz = won:lost games of this season.
 */
public record CandidateRanking(int rank, int singlesWins, int singlesLosses, int doublesWins, int doublesLosses) {

    public int singlesBalance() {
        return singlesWins - singlesLosses;
    }
}
