package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;

public interface SaveResultPort {

    /**
     * Upsert by match id - a corrected result replaces the prior snapshot.
     */
    void saveResult(ConfirmedResult result);
}
