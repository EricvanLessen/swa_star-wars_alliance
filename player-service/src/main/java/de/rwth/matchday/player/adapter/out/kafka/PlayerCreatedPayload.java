package de.rwth.matchday.player.adapter.out.kafka;


import de.rwth.matchday.player.domain.model.player.Player;

import java.util.List;
import java.util.UUID;

public record PlayerCreatedPayload(
        String name,
        UUID activeTeamId,
        Boolean active
) {
    public static PlayerCreatedPayload from(Player player) {

        return  new PlayerCreatedPayload(player.getName().name(), player.isInTeam()? player.getActiveTeamId().teamId() : null,  player.getActive());
    }
}
