package de.rwth.matchday.player.adapter.out.persistence.mysql.team;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.MatchFormat;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;
import de.rwth.matchday.player.domain.model.team.TeamName;

import java.util.stream.Collectors;

public class TeamMapper {
    static Team mapToDomainEntity(TeamJpaEntity team) {
        return new Team(new TeamId(team.getId()), new TeamName(team.getName()), MatchFormat.valueOf(team.getMatchFormat()), team.getMembers().stream().map(PlayerId::new).collect(Collectors.toSet()), team.isActive());
    }
    static TeamJpaEntity mapToJpaEntity(Team team) {
        return new TeamJpaEntity(team.getId().teamId(), team.getName().name(), team.getMatchFormat().name(), team.getMembers().stream().map(PlayerId::playerId).collect(Collectors.toSet()), team.isActive());
    }
}
