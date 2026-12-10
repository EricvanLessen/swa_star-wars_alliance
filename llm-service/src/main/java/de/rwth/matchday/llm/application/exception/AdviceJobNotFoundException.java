package de.rwth.matchday.llm.application.exception;

import de.rwth.matchday.llm.domain.exception.NotFoundException;
import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;

public class AdviceJobNotFoundException extends NotFoundException {
    public AdviceJobNotFoundException(AdviceJobId jobId) {
        super("Der KI-Auftrag mit der Id " + jobId + " konnte nicht gefunden werden.", "ADVICE_JOB_NOT_FOUND_EXCEPTION");
    }
}
