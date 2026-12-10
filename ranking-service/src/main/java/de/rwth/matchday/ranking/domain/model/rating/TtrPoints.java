package de.rwth.matchday.ranking.domain.model.rating;

public record TtrPoints(int value) {
    public TtrPoints {
        if (value < 0) throw new IllegalArgumentException("TTR points cannot be negative");
    }

    public TtrPoints applyDelta(int delta) {
        return new TtrPoints(Math.max(0, this.value + delta));
    }
}