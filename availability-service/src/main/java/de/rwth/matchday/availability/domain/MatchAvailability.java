package de.rwth.matchday.availability.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MatchAvailability {

    public enum WorkflowState { COLLECTING, COMPLETED }

    public record RecordOutcome(
            boolean justCompleted,
            boolean changedAfterCompletion,
            boolean valueChanged,
            Set<TeamId> teamsToSendToLineup) {}

    private final MatchId matchId;
    private Map<TeamId, Set<PlayerId>> expectedPlayersByTeam;
    private Set<PlayerId> expectedPlayers;
    private Instant kickoffAt;
    private String matchLocation;
    private String homeTeam;
    private String guestTeam;
    private final Map<PlayerId, AvailabilityStatus> responses = new LinkedHashMap<>();
    private final Set<TeamId> sentToLineupTeams = new LinkedHashSet<>();
    private WorkflowState state = WorkflowState.COLLECTING;

    private MatchAvailability(
            MatchId matchId,
            Map<TeamId, Set<PlayerId>> expectedPlayersByTeam,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam) {
        if (matchId == null) throw new IllegalArgumentException("matchId is required");
        if (kickoffAt == null) throw new IllegalArgumentException("kickoffAt is required");
        this.matchId = matchId;
        applySchedule(expectedPlayersByTeam, kickoffAt, matchLocation, homeTeam, guestTeam);
    }

    public static MatchAvailability start(
            MatchId matchId,
            Map<TeamId, Set<PlayerId>> expectedPlayersByTeam,
            Instant kickoffAt,
            String matchLocation) {
        return start(matchId, expectedPlayersByTeam, kickoffAt, matchLocation, "", "");
    }

    public static MatchAvailability start(
            MatchId matchId,
            Map<TeamId, Set<PlayerId>> expectedPlayersByTeam,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam) {
        return new MatchAvailability(
                matchId, expectedPlayersByTeam, kickoffAt, matchLocation, homeTeam, guestTeam);
    }

    private void applySchedule(
            Map<TeamId, Set<PlayerId>> playersByTeam,
            Instant newKickoffAt,
            String newLocation,
            String newHomeTeam,
            String newGuestTeam) {
        if (playersByTeam == null || playersByTeam.isEmpty()) {
            throw new IllegalArgumentException("teamIds must not be empty");
        }
        Map<TeamId, Set<PlayerId>> copy = new LinkedHashMap<>();
        Set<PlayerId> flattened = new LinkedHashSet<>();
        for (var entry : playersByTeam.entrySet()) {
            Set<PlayerId> members = entry.getValue() == null ? Set.of() : Set.copyOf(entry.getValue());
            copy.put(entry.getKey(), members);
            flattened.addAll(members);
        }
        if (flattened.isEmpty()) {
            throw new IllegalArgumentException("expectedPlayers must not be empty");
        }
        this.expectedPlayersByTeam = Collections.unmodifiableMap(copy);
        this.expectedPlayers = Set.copyOf(flattened);
        this.kickoffAt = newKickoffAt;
        this.matchLocation = newLocation == null ? "" : newLocation.strip();
        this.homeTeam = newHomeTeam == null ? "" : newHomeTeam.strip();
        this.guestTeam = newGuestTeam == null ? "" : newGuestTeam.strip();
    }

    public synchronized void resetForScheduleChange(
            Map<TeamId, Set<PlayerId>> updatedPlayersByTeam,
            Instant newKickoffAt,
            String newLocation) {
        resetForScheduleChange(updatedPlayersByTeam, newKickoffAt, newLocation, this.homeTeam, this.guestTeam);
    }

    public synchronized void resetForScheduleChange(
            Map<TeamId, Set<PlayerId>> updatedPlayersByTeam,
            Instant newKickoffAt,
            String newLocation,
            String newHomeTeam,
            String newGuestTeam) {
        if (newKickoffAt == null) throw new IllegalArgumentException("kickoffAt is required");
        String resolvedHome = (newHomeTeam == null || newHomeTeam.isBlank()) ? this.homeTeam : newHomeTeam;
        String resolvedGuest = (newGuestTeam == null || newGuestTeam.isBlank()) ? this.guestTeam : newGuestTeam;
        applySchedule(updatedPlayersByTeam, newKickoffAt, newLocation, resolvedHome, resolvedGuest);
        this.responses.clear();
        this.sentToLineupTeams.clear();
        this.state = WorkflowState.COLLECTING;
    }

    public synchronized RecordOutcome recordResponse(PlayerId playerId, AvailabilityStatus status) {
        if (playerId == null || status == null) {
            throw new IllegalArgumentException("playerId and status are required");
        }
        if (!expectedPlayers.contains(playerId)) {
            throw new IllegalArgumentException("Player " + playerId.value() + " is not expected for match " + matchId.value());
        }

        AvailabilityStatus previous = responses.put(playerId, status);
        boolean valueChanged = (previous != status);

        boolean wasCompleted = (state == WorkflowState.COMPLETED);
        boolean allEnteredNow = responses.keySet().containsAll(expectedPlayers);
        if (!wasCompleted && allEnteredNow) {
            state = WorkflowState.COMPLETED;
        }

        Set<TeamId> teamsToSend = new LinkedHashSet<>();
        for (var entry : expectedPlayersByTeam.entrySet()) {
            TeamId teamId = entry.getKey();
            Set<PlayerId> teamPlayers = entry.getValue();
            if (!teamPlayers.contains(playerId)) continue;

            if (sentToLineupTeams.contains(teamId)) {
                if (valueChanged) teamsToSend.add(teamId);
            } else if (!teamPlayers.isEmpty() && responses.keySet().containsAll(teamPlayers)) {
                teamsToSend.add(teamId);
            }
        }

        return new RecordOutcome(
                !wasCompleted && allEnteredNow,
                wasCompleted && valueChanged,
                valueChanged,
                Set.copyOf(teamsToSend));
    }

    /** Marks players who have not responded yet in this match as UNAVAILABLE. */
    public synchronized boolean markUnavailableIfMissing(Set<PlayerId> silentPlayers) {
        boolean updated = false;
        for (PlayerId playerId : silentPlayers) {
            if (expectedPlayers.contains(playerId) && !responses.containsKey(playerId)) {
                responses.put(playerId, AvailabilityStatus.UNAVAILABLE);
                updated = true;
            }
        }
        if (updated && responses.keySet().containsAll(expectedPlayers)) {
            state = WorkflowState.COMPLETED;
        }
        return updated;
    }

    public synchronized void markSentToLineup(TeamId teamId) {
        sentToLineupTeams.add(teamId);
    }

    public synchronized boolean isSentToLineup(TeamId teamId) {
        return sentToLineupTeams.contains(teamId);
    }

    public synchronized Set<PlayerId> getExpectedPlayersForTeam(TeamId teamId) {
        return expectedPlayersByTeam.getOrDefault(teamId, Set.of());
    }

    public synchronized List<PlayerId> getAvailablePlayersForTeam(TeamId teamId) {
        Set<PlayerId> members = expectedPlayersByTeam.getOrDefault(teamId, Set.of());
        return members.stream()
                .filter(p -> responses.get(p) == AvailabilityStatus.AVAILABLE)
                .toList();
    }

    public MatchId getMatchId() { return matchId; }
    public synchronized Set<TeamId> getTeamIds() { return expectedPlayersByTeam.keySet(); }
    public synchronized Set<PlayerId> getExpectedPlayers() { return expectedPlayers; }
    public synchronized Instant getKickoffAt() { return kickoffAt; }
    public synchronized String getMatchLocation() { return matchLocation; }
    public synchronized String getHomeTeam() { return homeTeam; }
    public synchronized String getGuestTeam() { return guestTeam; }
    public synchronized WorkflowState getState() { return state; }

    public synchronized Map<PlayerId, AvailabilityStatus> getResponses() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(responses));
    }

    public synchronized Set<PlayerId> getMissingPlayers() {
        Set<PlayerId> missing = new LinkedHashSet<>(expectedPlayers);
        missing.removeAll(responses.keySet());
        return Collections.unmodifiableSet(missing);
    }
}