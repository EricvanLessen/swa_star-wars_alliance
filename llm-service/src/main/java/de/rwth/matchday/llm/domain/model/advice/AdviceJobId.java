package de.rwth.matchday.llm.domain.model.advice;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object
 */
public record AdviceJobId(UUID adviceJobId) {

    public AdviceJobId {
        Objects.requireNonNull(adviceJobId, "adviceJobId must not be null");
    }

    public AdviceJobId() {
        this(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return adviceJobId.toString();
    }
}
