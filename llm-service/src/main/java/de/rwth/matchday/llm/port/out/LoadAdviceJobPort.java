package de.rwth.matchday.llm.port.out;

import de.rwth.matchday.llm.domain.model.advice.AdviceJob;
import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;

public interface LoadAdviceJobPort {

    /**
     * @return the job or null if it does not exist
     */
    AdviceJob loadAdviceJob(AdviceJobId jobId);
}
