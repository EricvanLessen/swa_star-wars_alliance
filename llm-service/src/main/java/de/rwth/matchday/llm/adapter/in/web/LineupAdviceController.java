package de.rwth.matchday.llm.adapter.in.web;

import de.rwth.matchday.llm.adapter.in.LineupAdviceMessages.AdviceRequestBody;
import de.rwth.matchday.llm.adapter.in.LineupAdviceMessages.AdviceResponseBody;
import de.rwth.matchday.llm.domain.model.advice.AdviceJob;
import de.rwth.matchday.llm.domain.model.advice.AdviceJobId;
import de.rwth.matchday.llm.port.in.GetAdviceJobQuery;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase;
import de.rwth.matchday.llm.port.in.StartLineupAdviceJobUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * a) synchronous request-response: POST /llm/lineup-recommendations -> 200 with the advice
 * b) asynchronous request-response: POST /llm/lineup-recommendation-jobs -> 202 + Location, then GET the job
 */
@RestController
@RequestMapping("/llm")
@RequiredArgsConstructor
public class LineupAdviceController {
    private final RecommendLineupUseCase recommendLineupUseCase;
    private final StartLineupAdviceJobUseCase startLineupAdviceJobUseCase;
    private final GetAdviceJobQuery getAdviceJobQuery;

    @PostMapping("/lineup-recommendations")
    public AdviceResponseBody recommend(@RequestBody AdviceRequestBody request) {
        return AdviceResponseBody.from(recommendLineupUseCase.recommend(request.toCommand()));
    }

    @PostMapping("/lineup-recommendation-jobs")
    public ResponseEntity<AdviceJobResponse> startJob(@RequestBody AdviceRequestBody request) {
        AdviceJob job = startLineupAdviceJobUseCase.start(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(job.getId()).toUri();
        return ResponseEntity.accepted().location(location).body(AdviceJobResponse.from(job));
    }

    @GetMapping("/lineup-recommendation-jobs/{jobId}")
    public AdviceJobResponse getJob(@PathVariable UUID jobId) {
        return AdviceJobResponse.from(getAdviceJobQuery.getJob(new AdviceJobId(jobId)));
    }

    public record AdviceJobResponse(UUID jobId, String status, AdviceResponseBody result, String error) {
        static AdviceJobResponse from(AdviceJob job) {
            return new AdviceJobResponse(job.getId().adviceJobId(), job.getStatus().name(),
                    job.getResult() == null ? null : AdviceResponseBody.from(job.getResult()), job.getError());
        }
    }
}
