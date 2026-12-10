package de.rwth.matchday.availability;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.LoadTeamPlayersPort;
import de.rwth.matchday.availability.port.out.PublishAvailabilityEventPort;
import java.util.Set;
import java.util.UUID;
import  java.util.Map;

import de.rwth.matchday.availability.port.out.SendLineupProposalPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AvailabilityHttpIntegrationTest {

 @Autowired MockMvc mvc;
 @MockitoBean LoadTeamPlayersPort teamPlayersPort;
 @MockitoBean PublishAvailabilityEventPort eventPort;
 @MockitoBean SendLineupProposalPort lineupProposalPort;

 @Test
 void fullWorkflowTriggersNotificationAllCollectedAndRecalculation() throws Exception {
  UUID matchId = UUID.randomUUID();
  UUID teamId = UUID.randomUUID();
  UUID player1 = UUID.randomUUID();
  UUID player2 = UUID.randomUUID();

  when(teamPlayersPort.loadPlayersForTeams(Set.of(new TeamId(teamId))))
          .thenReturn(Map.of(new TeamId(teamId), Set.of(new PlayerId(player1), new PlayerId(player2))));

  // 1. Start workflow -> notifies players
  mvc.perform(post("/availabilities/" + matchId + "/request")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                                {"teamIds":["%s"],"kickoffAt":"2026-12-12T17:00:00Z","matchLocation":"Halle West","rescheduled":false}
                                """.formatted(teamId)))
          .andExpect(status().isCreated())
          .andExpect(jsonPath("$.state").value("COLLECTING"))
          .andExpect(jsonPath("$.missingPlayers.length()").value(2));

  verify(eventPort).publishAvailabilityRequested(any(), eq(false));

  // 2. First player submits -> still COLLECTING, no lineup event yet
  mvc.perform(put("/availabilities/" + matchId + "/players/" + player1)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                                {"status":"AVAILABLE"}
                                """))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.state").value("COLLECTING"));

  verify(eventPort, never()).publishAllAvailabilitiesCollected(any());

  // 3. Last player submits -> COMPLETED, emits all-collected to lineup-service
  mvc.perform(put("/availabilities/" + matchId + "/players/" + player2)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                                {"status":"MAYBE"}
                                """))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.state").value("COMPLETED"))
          .andExpect(jsonPath("$.missingPlayers.length()").value(0));

  verify(eventPort).publishAllAvailabilitiesCollected(any());

  // 4. Compatibility endpoint returns only AVAILABLE players for player-service
  mvc.perform(get("/availabilities/matches/" + matchId))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.playerIds.length()").value(1))
          .andExpect(jsonPath("$.playerIds[0]").value(player1.toString()));

  // 5. Post-completion update -> emits availability-changed for lineup recalculation
  mvc.perform(put("/availabilities/" + matchId + "/players/" + player2)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                                {"status":"UNAVAILABLE"}
                                """))
          .andExpect(status().isOk());

  verify(eventPort).publishAvailabilityChanged(any(), eq(new PlayerId(player2)), eq(AvailabilityStatus.UNAVAILABLE));
 }

 @Test
 void unknownMatchReturnsEmptyAvailableListForPlayerServiceAnd404ForWorkflow() throws Exception {
  UUID unknown = UUID.randomUUID();
  mvc.perform(get("/availabilities/matches/" + unknown))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.playerIds.length()").value(0));
  mvc.perform(get("/availabilities/" + unknown))
          .andExpect(status().isNotFound());
 }
}