package de.rwth.matchday.llm.port.out;

import de.rwth.matchday.llm.domain.model.report.MatchReportInput;

import java.util.UUID;

public interface LoadMatchReportDataPort {

    /**
     * @return the report data or null if match-service does not know the match
     */
    MatchReportInput load(UUID matchId);
}
