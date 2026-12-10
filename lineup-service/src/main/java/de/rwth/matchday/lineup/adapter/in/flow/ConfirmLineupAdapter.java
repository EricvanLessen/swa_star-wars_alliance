package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.LineupStatus;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.in.ConfirmLineupUseCase;
import de.rwth.matchday.lineup.port.in.ConfirmLineupUseCase.ConfirmLineupCommand;
import de.rwth.matchday.lineup.port.in.GetLineupQuery;
import de.rwth.matchday.lineup.port.in.ReviewLineupUseCase;
import de.rwth.matchday.lineup.port.in.ReviewLineupUseCase.ReviewLineupCommand;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.BpmnError;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Confirm lineup" (LineupProposalProcess): R6 four-eyes principle - the reviewer entered in the
 * Tasklist reviews, the captain (proposer) confirms. LineupService publishes LineupConfirmedEvent (Kafka/MQTT),
 * notification-service informs the players.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class ConfirmLineupAdapter implements JavaDelegate {
    private final GetLineupQuery getLineupQuery;
    private final ReviewLineupUseCase reviewLineupUseCase;
    private final ConfirmLineupUseCase confirmLineupUseCase;

    @Override
    public void execute(DelegateExecution context) {
        LineupId lineupId = new LineupId(UUID.fromString((String) context.getVariable(FlowVariables.LINEUP_ID)));
        try {
            PlayerId reviewer = new PlayerId(UUID.fromString(((String) context.getVariable(FlowVariables.REVIEWER_ID)).trim()));
            PlayerId captain = new PlayerId(UUID.fromString((String) context.getVariable(FlowVariables.CAPTAIN_ID)));
            // a second attempt after INVALID_DECISION must not review twice
            if (getLineupQuery.getLineup(lineupId).getStatus() == LineupStatus.PROPOSED) {
                reviewLineupUseCase.review(new ReviewLineupCommand(lineupId, reviewer));
            }
            confirmLineupUseCase.confirm(new ConfirmLineupCommand(lineupId, captain));
            context.setVariable(FlowVariables.DECISION_ERROR, null);
        } catch (DomainException | IllegalArgumentException e) {
            // e.g. reviewer = proposer or not a team member: the captain has to decide again
            context.setVariable(FlowVariables.DECISION_ERROR, e.getMessage());
            throw new BpmnError(FlowVariables.ERROR_INVALID_DECISION, e.getMessage());
        }
    }
}
