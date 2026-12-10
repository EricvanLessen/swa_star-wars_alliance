package de.rwth.matchday.llm.domain.model.exception;

import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;
import de.rwth.matchday.llm.domain.exception.InvalidStateException;

public class AdviceJobAlreadyFinishedException extends InvalidStateException {
    public AdviceJobAlreadyFinishedException(AdviceJobId jobId) {
        super("Der KI-Auftrag " + jobId + " ist bereits abgeschlossen.", "ADVICE_JOB_ALREADY_FINISHED_EXCEPTION");
    }
}
