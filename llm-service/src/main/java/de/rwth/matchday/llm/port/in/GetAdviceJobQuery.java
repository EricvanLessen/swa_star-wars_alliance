package de.rwth.matchday.llm.port.in;

import de.rwth.matchday.llm.domain.model.advice.AdviceJob;
import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;

public interface GetAdviceJobQuery {
    AdviceJob getJob(AdviceJobId jobId);
}
