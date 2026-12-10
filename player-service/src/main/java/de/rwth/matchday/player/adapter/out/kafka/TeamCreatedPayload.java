package de.rwth.matchday.player.adapter.out.kafka;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.Team;


import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record TeamCreatedPayload(
        String name,
        String matchFormat,
        Set<UUID> members,
        Boolean active

) {
    public static TeamCreatedPayload from(Team team) {
        return new TeamCreatedPayload(team.getName().name(), team.getMatchFormat().name(), team.getMembers().stream().map(PlayerId::playerId).collect(Collectors.toSet()), team.getActive());
    }
}
