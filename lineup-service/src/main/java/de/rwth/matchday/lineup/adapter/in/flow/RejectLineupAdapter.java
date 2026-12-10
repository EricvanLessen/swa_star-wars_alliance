package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.RejectionReason;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase.RejectLineupCommand;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.BpmnError;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Reject lineup" (LineupProposalProcess): the reviewer did not approve the AI-based proposal.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class RejectLineupAdapter implements JavaDelegate {
    static final String DEFAULT_REASON = "Vorschlag bei der Prüfung abgelehnt";

    private final RejectLineupUseCase rejectLineupUseCase;

    @Override
    public void execute(DelegateExecution context) {
        String reason = (String) context.getVariable(FlowVariables.REJECTION_REASON);
        try {
            rejectLineupUseCase.reject(new RejectLineupCommand(
                    new LineupId(UUID.fromString((String) context.getVariable(FlowVariables.LINEUP_ID))),
                    new PlayerId(UUID.fromString(((String) context.getVariable(FlowVariables.REVIEWER_ID)).trim())),
                    new RejectionReason(reason == null || reason.isBlank() ? DEFAULT_REASON : reason)));
            context.setVariable(FlowVariables.DECISION_ERROR, null);
        } catch (DomainException | IllegalArgumentException e) {
            context.setVariable(FlowVariables.DECISION_ERROR, e.getMessage());
            throw new BpmnError(FlowVariables.ERROR_INVALID_DECISION, e.getMessage());
        }
    }
}
