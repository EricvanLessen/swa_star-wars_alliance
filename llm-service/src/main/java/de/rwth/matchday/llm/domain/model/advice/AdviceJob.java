package de.rwth.matchday.llm.domain.model.advice;

import de.rwth.matchday.llm.domain.model.exception.AdviceJobAlreadyFinishedException;
import lombok.Getter;

import java.time.Instant;

/**
 * Aggregate Root: asynchronous request-response (Ex5 Task 2.2 b). PENDING -> DONE | FAILED, finished only once.
 */
@Getter
public class AdviceJob {
    private final AdviceJobId id;
    private final Instant createdAt;
    // written last and volatile: a reader on another thread that sees DONE/FAILED also sees result/error
    private volatile AdviceJobStatus status;
    private LineupAdvice result;
    private String error;

    private AdviceJob(AdviceJobId id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt;
        this.status = AdviceJobStatus.PENDING;
    }

    public static AdviceJob start() {
        return new AdviceJob(new AdviceJobId(), Instant.now());
    }

    public void complete(LineupAdvice advice) {
        requirePending();
        this.result = advice;
        this.status = AdviceJobStatus.DONE;
    }

    public void fail(String error) {
        requirePending();
        this.error = error;
        this.status = AdviceJobStatus.FAILED;
    }

    private void requirePending() {
        if (status != AdviceJobStatus.PENDING) {
            throw new AdviceJobAlreadyFinishedException(id);
        }
    }
}
