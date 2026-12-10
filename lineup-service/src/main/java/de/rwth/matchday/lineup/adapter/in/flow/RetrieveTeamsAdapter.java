package de.rwth.matchday.lineup.adapter.in.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadSquadPort;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.BpmnError;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.operaton.spin.plugin.variable.SpinValues;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Service task "Load squad" (LineupProposalProcess): synchronous call to player-service via LoadSquadPort.
 * player-service has no captain role yet - the first squad member acts as captain (proposes and confirms),
 * the second one is suggested as reviewer (four-eyes principle, R6).
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class RetrieveTeamsAdapter implements JavaDelegate {
    private final ObjectMapper objectMapper;
    private final LoadSquadPort loadSquadPort;

    @Override
    public void execute(DelegateExecution context) throws Exception {
        TeamId teamId = new TeamId(UUID.fromString((String) context.getVariable(FlowVariables.TEAM_ID)));
        Squad squad = loadSquadPort.loadSquad(teamId);
        if (squad == null || squad.members().isEmpty()) {
            throw new BpmnError(FlowVariables.ERROR_TEAM_NOT_FOUND, "Team " + teamId.teamId() + " ist nicht bekannt");
        }
        List<PlayerId> members = squad.members();
        context.setVariable(FlowVariables.SQUAD, SpinValues.jsonValue(objectMapper.writeValueAsString(squad)).create());
        context.setVariable(FlowVariables.CAPTAIN_ID, members.get(0).playerId().toString());
        context.setVariable(FlowVariables.REVIEWER_ID, members.get(members.size() > 1 ? 1 : 0).playerId().toString());
    }
}
