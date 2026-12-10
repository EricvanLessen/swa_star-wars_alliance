package de.rwth.matchday.lineup.adapter.in.flow;

/**
 * Names of the process variables shared by the BPMN models (src/main/resources/bpmn) and the glue code.
 * Ids are stored as strings so that they are readable in Cockpit and can be used in message correlation.
 */
public final class FlowVariables {
    public static final String MATCH_ID = "matchId";
    public static final String TEAM_ID = "teamId";
    public static final String AVAILABLE_PLAYERS = "availablePlayers";
    public static final String SQUAD = "squad";
    public static final String CAPTAIN_ID = "captainId";
    public static final String REVIEWER_ID = "reviewerId";
    public static final String RANKING = "ranking";
    public static final String RANKED_PLAYERS = "rankedPlayers";
    public static final String RECOMMENDATION_ID = "recommendationId";
    public static final String RECOMMENDATION_COMPLETED = "recommendationCompleted";
    public static final String RECOMMENDATION_IDS = "recommendationIds";
    public static final String RECOMMENDATION_COUNT = "recommendationCount";
    public static final String LINEUP_ID = "lineupId";
    public static final String PROPOSED_LINEUP = "proposedLineup";
    public static final String APPROVED = "approved";
    public static final String REJECTION_REASON = "rejectionReason";
    public static final String DECISION_ERROR = "decisionError";
    public static final String FAILURE_REASON = "failureReason";
    public static final String PLAYED_MATCH_ID = "playedMatchId";
    public static final String CHANGE_SUGGESTED = "changeSuggested";
    public static final String SUGGESTED_CHANGES = "suggestedChanges";
    public static final String RATIONALE = "rationale";
    public static final String ACCEPT_CHANGE = "acceptChange";

    // BPMN error codes (business exceptions that the models handle explicitly)
    public static final String ERROR_TEAM_NOT_FOUND = "TEAM_NOT_FOUND";
    public static final String ERROR_LINEUP_NOT_POSSIBLE = "LINEUP_NOT_POSSIBLE";
    public static final String ERROR_INVALID_DECISION = "INVALID_DECISION";

    private FlowVariables() {
    }
}
