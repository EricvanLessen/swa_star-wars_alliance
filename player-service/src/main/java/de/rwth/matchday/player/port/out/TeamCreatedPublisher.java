package de.rwth.matchday.player.port.out;

import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.team.Team;

public interface TeamCreatedPublisher {
    void publishTeamCreated(Team team);
}
