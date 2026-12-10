package de.rwth.matchday.llm.port.in;

import de.rwth.matchday.llm.domain.model.report.MatchReport;
import de.rwth.matchday.llm.domain.model.report.MatchReportInput;

public interface GenerateMatchReportUseCase {
    MatchReport generate(MatchReportInput input);
}
