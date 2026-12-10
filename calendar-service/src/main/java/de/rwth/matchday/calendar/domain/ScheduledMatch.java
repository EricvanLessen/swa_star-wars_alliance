package de.rwth.matchday.calendar.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/** Aggregate root of the Calendar bounded context. */
public final class ScheduledMatch {
    private final MatchId id;
    private final FixtureKey fixtureKey;
    private final int matchDay;
    private final String season;
    private final String homeTeam;
    private final String guestTeam;
    private MatchTimeSlot timeSlot;
    private String matchLocation;
    private Set<TeamId> teamIds;          // [NEW] Both teams' IDs for notifications/availability
    private boolean reminderSent;         // [NEW] Ensures 3-day reminder fires once per timeSlot

    private ScheduledMatch(
            MatchId id,
            FixtureKey fixtureKey,
            int matchDay,
            String season,
            String homeTeam,
            String guestTeam,
            MatchTimeSlot timeSlot,
            String matchLocation,
            Set<TeamId> teamIds) {
        this.id = id;
        this.fixtureKey = fixtureKey;
        this.matchDay = matchDay;
        this.season = season;
        this.homeTeam = homeTeam;
        this.guestTeam = guestTeam;
        this.timeSlot = timeSlot;
        this.matchLocation = matchLocation;
        this.teamIds = teamIds == null ? Set.of() : Set.copyOf(teamIds);
        this.reminderSent = false;
    }

    /** Backwards-compatible factory when teamIds are not yet resolved. */
    public static ScheduledMatch fromFixture(LeagueFixture fixture) {
        return fromFixture(fixture, Set.of());
    }

    /** [NEW] Factory used once home/guest TeamIds have been resolved. */
    public static ScheduledMatch fromFixture(LeagueFixture fixture, Set<TeamId> teamIds) {
        if (fixture == null) throw new IllegalArgumentException("fixture is required");
        FixtureKey key = fixture.toKey();
        MatchId id = MatchId.fromKey(key);
        return new ScheduledMatch(
                id, key, fixture.matchDay(), fixture.season(),
                fixture.homeTeam(), fixture.guestTeam(),
                fixture.timeSlot(), fixture.matchLocation(),
                teamIds);
    }

    /**
     * [ADAPTED] Updates timeSlot/location, resets reminderSent if the kickoff changed,
     * and returns true if anything actually changed (avoids redundant MQTT events on re-import).
     */
    public synchronized boolean reschedule(MatchTimeSlot newTimeSlot, String newLocation) {
        if (newTimeSlot == null) throw new IllegalArgumentException("newTimeSlot is required");
        String normalizedLocation = newLocation == null ? "" : newLocation.strip();

        boolean timeChanged = !this.timeSlot.equals(newTimeSlot);
        boolean locationChanged = !this.matchLocation.equals(normalizedLocation);

        if (timeChanged) {
            this.reminderSent = false; // New kickoff time -> allow a fresh 3-day reminder
        }
        this.timeSlot = newTimeSlot;
        this.matchLocation = normalizedLocation;
        return timeChanged || locationChanged;
    }

    /** [NEW] Refreshes resolved team IDs if a schedule is re-imported after teams are registered. */
    public synchronized void updateTeamIds(Set<TeamId> updatedTeamIds) {
        if (updatedTeamIds != null && !updatedTeamIds.isEmpty()) {
            this.teamIds = Set.copyOf(updatedTeamIds);
        }
    }

    /** [NEW] True when kickoff is in the future, within leadTime (3 days), and not reminded yet. */
    public synchronized boolean isReminderDue(Instant now, Duration leadTime) {
        if (now == null || leadTime == null || leadTime.isNegative()) {
            throw new IllegalArgumentException("now and non-negative leadTime are required");
        }
        if (reminderSent || teamIds.isEmpty()) {
            return false;
        }
        Instant kickoff = timeSlot.start();
        return kickoff.isAfter(now) && !kickoff.isAfter(now.plus(leadTime));
    }

    /** [NEW] Marks the 3-day reminder as dispatched for the current timeSlot. */
    public synchronized void markReminderSent() {
        this.reminderSent = true;
    }

    public MatchId getId() { return id; }
    public FixtureKey getFixtureKey() { return fixtureKey; }
    public int getMatchDay() { return matchDay; }
    public String getSeason() { return season; }
    public String getHomeTeam() { return homeTeam; }
    public String getGuestTeam() { return guestTeam; }
    public synchronized MatchTimeSlot getTimeSlot() { return timeSlot; }
    public synchronized String getMatchLocation() { return matchLocation; }
    public synchronized Set<TeamId> getTeamIds() { return teamIds; }
    public synchronized boolean isReminderSent() { return reminderSent; }
}