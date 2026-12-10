package de.rwth.matchday.llm.adapter.out.persistence;

import de.rwth.matchday.llm.domain.model.advice.AdviceJob;
import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;
import de.rwth.matchday.llm.port.out.LoadAdviceJobPort;
import de.rwth.matchday.llm.port.out.SaveAdviceJobPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory mockup: jobs are lost on restart (lineup-service then gets 404 and uses its fallback).
 */
@Repository
@Profile("mockup")
public class AdviceJobRepositoryMockup implements LoadAdviceJobPort, SaveAdviceJobPort {
    private final Map<AdviceJobId, AdviceJob> jobs = new ConcurrentHashMap<>();

    @Override
    public AdviceJob loadAdviceJob(AdviceJobId jobId) {
        return jobs.get(jobId);
    }

    @Override
    public void saveAdviceJob(AdviceJob job) {
        jobs.put(job.getId(), job);
    }
}
