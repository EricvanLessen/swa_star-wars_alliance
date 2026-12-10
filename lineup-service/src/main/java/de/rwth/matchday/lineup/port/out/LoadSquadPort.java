package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

public interface LoadSquadPort {

    /**
     * @return the squad or null if the team does not exist
     * @throws de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException if the team cannot be loaded
     */
    Squad loadSquad(TeamId teamId);
}
