package de.rwth.matchday.match.port.out;

import de.rwth.matchday.match.domain.model.match.MatchFormat;

import java.util.List;
import java.util.UUID;

public interface PlayerPort {
    public Team getTeam(de.rwth.matchday.match.domain.model.match.Team team);
    public Player getPlayer(de.rwth.matchday.match.domain.model.individualmatch.Player player);
    public record Player(UUID id, String name, boolean active) {
    }
    public record Team(UUID id, String matchFormat, String name, List<UUID> members) {

    }

}
