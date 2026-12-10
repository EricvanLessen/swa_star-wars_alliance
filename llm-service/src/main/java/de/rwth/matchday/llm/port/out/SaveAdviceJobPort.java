package de.rwth.matchday.llm.port.out;

import de.rwth.matchday.llm.domain.model.advice.AdviceJob;

public interface SaveAdviceJobPort {
    void saveAdviceJob(AdviceJob job);
}
