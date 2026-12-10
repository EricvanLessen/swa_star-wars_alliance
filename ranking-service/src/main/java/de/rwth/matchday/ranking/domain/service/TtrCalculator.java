package de.rwth.matchday.ranking.domain.service;

import de.rwth.matchday.ranking.domain.model.rating.TtrPoints;

public final class TtrCalculator {
    public static final int DEFAULT_K_FACTOR = 16;

    public double winProbability(TtrPoints playerTtr, TtrPoints opponentTtr) {
        double exponent = (opponentTtr.value() - playerTtr.value()) / 150.0;
        return 1.0 / (1.0 + Math.pow(10.0, exponent));
    }

    public int calculateDelta(TtrPoints playerTtr, TtrPoints opponentTtr, boolean won, int kFactor) {
        if (kFactor <= 0) throw new IllegalArgumentException("kFactor must be positive");
        double pA = winProbability(playerTtr, opponentTtr);
        int winDelta = (int) Math.round((1.0 - pA) * kFactor);
        return won ? winDelta : (winDelta - kFactor);
    }
}