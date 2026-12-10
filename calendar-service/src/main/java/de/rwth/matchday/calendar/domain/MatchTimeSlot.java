package de.rwth.matchday.calendar.domain;

import java.time.Duration;
import java.time.Instant;

public record MatchTimeSlot(Instant start, Instant end) {
    public MatchTimeSlot {
        if (start == null || end == null) {
            throw new IllegalArgumentException("startTimestamp and endTimestamp are required");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("endTimestamp must be after startTimestamp");
        }
    }

    public Duration duration() {
        return Duration.between(start, end);
    }

    public boolean overlaps(MatchTimeSlot other) {
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }
}