package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.RejectionReason;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.in.GetLineupQuery;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase.RejectLineupCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Compensation handler of "Propose lineup": the captain did not decide before the review deadline, so the
 * proposal is withdrawn (rejected) - otherwise it would block a new proposal for the match (R1).
 */
@Slf4j
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class WithdrawLineupAdapter implements JavaDelegate {
    static final String REASON = "Vorschlag zurückgezogen: Frist für die Prüfung abgelaufen";

    private final GetLineupQuery getLineupQuery;
    private final RejectLineupUseCase rejectLineupUseCase;

    @Override
    public void execute(DelegateExecution context) {
        LineupId lineupId = new LineupId(UUID.fromString((String) context.getVariable(FlowVariables.LINEUP_ID)));
        if (!getLineupQuery.getLineup(lineupId).isOpen()) {
            log.info("Lineup {} is no longer open, nothing to withdraw", lineupId);
            return;
        }
        rejectLineupUseCase.reject(new RejectLineupCommand(lineupId,
                new PlayerId(UUID.fromString((String) context.getVariable(FlowVariables.CAPTAIN_ID))),
                new RejectionReason(REASON)));
    }
}
