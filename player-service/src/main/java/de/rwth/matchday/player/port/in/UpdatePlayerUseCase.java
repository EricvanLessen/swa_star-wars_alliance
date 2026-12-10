package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.TeamId;

public interface UpdatePlayerUseCase {
    // Application: Command
    public record UpdatePlayerCommand(PlayerId id, String name, TeamId teamId, Boolean active) {
    }

    public Player update(UpdatePlayerCommand updatePlayerCommand);
}
