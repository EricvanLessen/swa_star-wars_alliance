package de.rwth.matchday.calendar.domain;

/** Parsed fixture input produced by inbound adapters; carries no generated MatchId. */
public record LeagueFixture(
        int matchDay,
        MatchTimeSlot timeSlot,
        String homeTeam,
        String guestTeam,
        String matchLocation,
        String season
) {
    public LeagueFixture {
        if (matchDay < 1) throw new IllegalArgumentException("matchDay must be >= 1");
        if (timeSlot == null) throw new IllegalArgumentException("timeSlot is required");
        if (homeTeam == null || homeTeam.isBlank()) throw new IllegalArgumentException("homeTeam is required");
        if (guestTeam == null || guestTeam.isBlank()) throw new IllegalArgumentException("guestTeam is required");
        if (season == null || season.isBlank()) throw new IllegalArgumentException("season is required");

        homeTeam = homeTeam.strip();
        guestTeam = guestTeam.strip();
        if (homeTeam.equalsIgnoreCase(guestTeam)) {
            throw new IllegalArgumentException("homeTeam and guestTeam must be different");
        }
        matchLocation = matchLocation == null ? "" : matchLocation.strip();
        season = season.strip();
    }

    public FixtureKey toKey() {
        return new FixtureKey(season, matchDay, homeTeam, guestTeam);
    }
}