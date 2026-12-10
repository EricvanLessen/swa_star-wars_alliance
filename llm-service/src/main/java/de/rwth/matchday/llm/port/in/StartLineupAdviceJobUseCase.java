package de.rwth.matchday.llm.port.in;

import de.rwth.matchday.llm.domain.model.advice.AdviceJob;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase.RecommendLineupCommand;

/**
 * Ex5 Task 2.2 b) asynchronous request-response: returns at once with a PENDING job, the client polls.
 */
public interface StartLineupAdviceJobUseCase {
    AdviceJob start(RecommendLineupCommand command);
}
