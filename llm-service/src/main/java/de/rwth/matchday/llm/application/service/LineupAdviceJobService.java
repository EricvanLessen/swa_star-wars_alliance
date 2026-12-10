package de.rwth.matchday.llm.application.service;

import de.rwth.matchday.llm.application.exception.AdviceJobNotFoundException;
import de.rwth.matchday.llm.domain.model.advice.AdviceJob;
import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;
import de.rwth.matchday.llm.domain.model.advice.LineupAdvice;
import de.rwth.matchday.llm.domain.model.advice.LineupAdviceRequest;
import de.rwth.matchday.llm.port.in.GetAdviceJobQuery;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase.RecommendLineupCommand;
import de.rwth.matchday.llm.port.in.StartLineupAdviceJobUseCase;
import de.rwth.matchday.llm.port.out.LoadAdviceJobPort;
import de.rwth.matchday.llm.port.out.SaveAdviceJobPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

/**
 * Runs the (slow) model call in the background; the client gets the job id at once and polls.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LineupAdviceJobService implements StartLineupAdviceJobUseCase, GetAdviceJobQuery {
    private final RecommendLineupUseCase recommendLineupUseCase;
    private final LoadAdviceJobPort loadAdviceJobPort;
    private final SaveAdviceJobPort saveAdviceJobPort;
    private final TaskExecutor taskExecutor;

    @Override
    public AdviceJob start(RecommendLineupCommand command) {
        // reject invalid requests synchronously (422) instead of creating a job that fails for sure
        new LineupAdviceRequest(command.matchFormat(), command.playersNeeded(), command.candidates(), command.plannedSingles());
        AdviceJob job = AdviceJob.start();
        saveAdviceJobPort.saveAdviceJob(job);
        taskExecutor.execute(() -> run(job.getId(), command));
        return job;
    }

    @Override
    public AdviceJob getJob(AdviceJobId jobId) {
        AdviceJob job = loadAdviceJobPort.loadAdviceJob(jobId);
        if (job == null) {
            throw new AdviceJobNotFoundException(jobId);
        }
        return job;
    }

    private void run(AdviceJobId jobId, RecommendLineupCommand command) {
        AdviceJob job = getJob(jobId);
        try {
            LineupAdvice advice = recommendLineupUseCase.recommend(command);
            job.complete(advice);
        } catch (RuntimeException e) {
            // invalid model answer or model unreachable - the client sees FAILED and uses its fallback
            log.warn("Advice job {} failed: {}", jobId, e.getMessage());
            job.fail(e.getMessage());
        }
        saveAdviceJobPort.saveAdviceJob(job);
    }
}
