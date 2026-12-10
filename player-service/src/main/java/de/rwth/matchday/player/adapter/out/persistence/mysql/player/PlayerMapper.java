package de.rwth.matchday.player.adapter.out.persistence.mysql.player;

import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.player.PlayerName;
import de.rwth.matchday.player.domain.model.team.TeamId;

public class PlayerMapper {
    static Player mapToDomainEntity(PlayerJpaEntity player) {
        return new Player(new PlayerId(player.getId()), new PlayerName(player.getName()),new TeamId(player.getActiveTeamId()), player.isActive() );
    }
    static PlayerJpaEntity mapToJpaEntity(Player player) {
        return new PlayerJpaEntity(player.getId().playerId(), player.getName().name(), player.isInTeam() ? player.getActiveTeamId().teamId() : null, player.isActive());
    }
}
