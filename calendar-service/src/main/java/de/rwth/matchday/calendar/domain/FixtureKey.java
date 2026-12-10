package de.rwth.matchday.calendar.domain;

import java.util.Locale;

public record FixtureKey(
        String season,
        int matchDay,
        String homeTeam,
        String guestTeam
) {
    public FixtureKey {
        if (season == null || season.isBlank()) {
            throw new IllegalArgumentException("season is required");
        }
        if (matchDay < 1) {
            throw new IllegalArgumentException("matchDay must be >= 1");
        }
        if (homeTeam == null || homeTeam.isBlank() || guestTeam == null || guestTeam.isBlank()) {
            throw new IllegalArgumentException("homeTeam and guestTeam are required");
        }

        season = normalize(season);
        homeTeam = normalize(homeTeam);
        guestTeam = normalize(guestTeam);

        if (homeTeam.equals(guestTeam)) {
            throw new IllegalArgumentException("homeTeam and guestTeam must be different");
        }
    }

    private static String normalize(String value) {
        return value.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** Length-prefixed canonical key prevents delimiter collisions when hashing. */
    public String canonicalString() {
        return "matchday:calendar:v1"
                + "|" + season.length() + ":" + season
                + "|" + matchDay
                + "|" + homeTeam.length() + ":" + homeTeam
                + "|" + guestTeam.length() + ":" + guestTeam;
    }
}