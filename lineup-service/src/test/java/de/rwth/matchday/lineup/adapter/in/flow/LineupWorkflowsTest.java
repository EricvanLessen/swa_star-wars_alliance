package de.rwth.matchday.lineup.adapter.in.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.lineup.adapter.out.player.DummyPlayerDataAdapter;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupStatus;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.port.in.GetLineupQuery;
import org.junit.jupiter.api.Test;
import org.operaton.bpm.engine.HistoryService;
import org.operaton.bpm.engine.ManagementService;
import org.operaton.bpm.engine.RuntimeService;
import org.operaton.bpm.engine.TaskService;
import org.operaton.bpm.engine.history.HistoricActivityInstance;
import org.operaton.bpm.engine.runtime.Job;
import org.operaton.bpm.engine.runtime.ProcessInstance;
import org.operaton.bpm.engine.task.Task;
import org.operaton.spin.plugin.variable.SpinValues;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the executable workflows (src/main/resources/bpmn) in the embedded engine with dummy squad data; llm-service is not
 * running, so the AI suggestion is the fallback. The job executor is off: the test executes the async
 * continuations (and the deadline timer) itself.
 */
@SpringBootTest(properties = {"lineup.squad.source=dummy", "llm.service.url=http://localhost:1",
        "operaton.bpm.job-execution.enabled=false"})
class LineupWorkflowsTest {
    private static final String TEAM = DummyPlayerDataAdapter.HERREN_1.toString();

    @Autowired
    private RuntimeService runtimeService;
    @Autowired
    private TaskService taskService;
    @Autowired
    private ManagementService managementService;
    @Autowired
    private HistoryService historyService;
    @Autowired
    private GetLineupQuery getLineupQuery;
    @Autowired
    private ObjectMapper objectMapper;

    private static String player(int position) {
        return String.format("22222222-2222-2222-0001-%012d", position);
    }

    private ProcessInstance start(String matchId, int availablePlayers) {
        return start(matchId, TEAM, 1, availablePlayers);
    }

    private ProcessInstance start(String matchId, String team, int teamNumber, int availablePlayers) {
        String available = IntStream.rangeClosed(1, availablePlayers)
                .mapToObj(position -> String.format("22222222-2222-2222-%04d-%012d", teamNumber, position))
                .collect(Collectors.joining(","));
        ProcessInstance instance = runtimeService.startProcessInstanceByMessage("All_Availabilities_Submitted",
                matchId + ":" + team, Map.of("matchId", matchId, "teamId", team, "availablePlayers", available));
        executeJobs(instance);
        return instance;
    }

    private void executeJobs(ProcessInstance instance) {
        List<Job> jobs;
        while (!(jobs = managementService.createJobQuery().processInstanceId(instance.getId()).executable().list()).isEmpty()) {
            jobs.forEach(job -> managementService.executeJob(job.getId()));
        }
    }

    private Task reviewTask(ProcessInstance instance) {
        return taskService.createTaskQuery().processInstanceId(instance.getId()).taskDefinitionKey("UserTask_ReviewLineup").singleResult();
    }

    private Lineup lineup(String matchId) {
        List<Lineup> lineups = getLineupQuery.getLineupsForMatch(new MatchId(UUID.fromString(matchId)));
        assertThat(lineups).hasSize(1);
        return lineups.getFirst();
    }

    private List<String> passedActivities(ProcessInstance instance) {
        return historyService.createHistoricActivityInstanceQuery().processInstanceId(instance.getId()).list().stream()
                .map(HistoricActivityInstance::getActivityId).toList();
    }

    private boolean ended(ProcessInstance instance) {
        return runtimeService.createProcessInstanceQuery().processInstanceId(instance.getId()).singleResult() == null;
    }

    @Test
    void approvedProposalIsReviewedAndConfirmed() {
        String matchId = UUID.randomUUID().toString();
        ProcessInstance instance = start(matchId, 8);

        Task review = reviewTask(instance);
        assertThat(review).isNotNull();
        assertThat(lineup(matchId).getStatus()).isEqualTo(LineupStatus.PROPOSED);
        assertThat((String) runtimeService.getVariable(instance.getId(), "proposedLineup")).isNotBlank();

        taskService.complete(review.getId(), Map.of("reviewerId", player(2), "approved", true));

        assertThat(ended(instance)).isTrue();
        assertThat(lineup(matchId).getStatus()).isEqualTo(LineupStatus.CONFIRMED);
        assertThat(passedActivities(instance)).contains("Task_ConfirmLineup", "End_Confirmed");
    }

    @Test
    void invalidDecisionReturnsToTheReview() {
        String matchId = UUID.randomUUID().toString();
        ProcessInstance instance = start(matchId, 8);

        // four-eyes principle: the captain (first squad member) proposed the lineup and must not review it
        taskService.complete(reviewTask(instance).getId(), Map.of("reviewerId", player(1), "approved", true));

        assertThat(ended(instance)).isFalse();
        assertThat(runtimeService.getVariable(instance.getId(), "decisionError")).isNotNull();
        taskService.complete(reviewTask(instance).getId(), Map.of("reviewerId", player(2), "approved", false,
                "rejectionReason", "Doppel 1 tauschen"));

        assertThat(ended(instance)).isTrue();
        assertThat(lineup(matchId).getStatus()).isEqualTo(LineupStatus.REJECTED);
    }

    @Test
    void missedReviewDeadlineWithdrawsTheProposal() {
        String matchId = UUID.randomUUID().toString();
        ProcessInstance instance = start(matchId, 8);

        Job deadline = managementService.createJobQuery().processInstanceId(instance.getId()).timers()
                .activityId("Timer_ReviewDeadline").singleResult();
        managementService.executeJob(deadline.getId());

        assertThat(ended(instance)).isTrue();
        assertThat(lineup(matchId).getStatus()).isEqualTo(LineupStatus.REJECTED);
        assertThat(passedActivities(instance)).contains("Task_WithdrawLineup", "End_Withdrawn");
    }

    @Test
    void tooFewAvailablePlayersEndWithoutLineup() {
        String matchId = UUID.randomUUID().toString();
        ProcessInstance instance = start(matchId, 2);

        assertThat(ended(instance)).isTrue();
        assertThat(getLineupQuery.getLineupsForMatch(new MatchId(UUID.fromString(matchId)))).isEmpty();
        assertThat(passedActivities(instance)).contains("End_NoLineup");
    }

    private ProcessInstance rankingUpdated(String team) throws Exception {
        String ranking = objectMapper.writeValueAsString(PlayerRanking.empty(DummyPlayerDataAdapter.HERREN_4));
        ProcessInstance instance = runtimeService.startProcessInstanceByMessage("PlayerRankingUpdatedEvent",
                UUID.randomUUID().toString(), Map.of("teamId", team, "playedMatchId", UUID.randomUUID().toString(),
                        "ranking", SpinValues.jsonValue(ranking).create()));
        executeJobs(instance);
        return instance;
    }

    @Test
    void rankingUpdateChecksThePlannedLineup() throws Exception {
        String team = DummyPlayerDataAdapter.HERREN_4.toString();
        start(UUID.randomUUID().toString(), team, 4, 5);

        ProcessInstance check = rankingUpdated(team);

        // llm-service is not running: the fallback keeps the planned lineup, nobody has to decide
        assertThat(ended(check)).isTrue();
        assertThat(passedActivities(check)).contains("Call_AwaitCheck", "Task_EvaluateVerdict", "End_PlannedKept", "End_AllChecked");
    }

    @Test
    void rankingUpdateWithoutPlannedLineupEndsImmediately() throws Exception {
        ProcessInstance check = rankingUpdated(UUID.randomUUID().toString());

        assertThat(ended(check)).isTrue();
        assertThat(passedActivities(check)).contains("End_NothingToCheck");
    }
}
