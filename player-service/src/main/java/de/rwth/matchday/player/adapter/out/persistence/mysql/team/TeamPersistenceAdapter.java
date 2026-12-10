package de.rwth.matchday.player.adapter.out.persistence.mysql.team;

import de.rwth.matchday.player.adapter.out.persistence.mysql.player.PlayerJpaRepository;
import de.rwth.matchday.player.application.exception.TeamNotFoundException;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;
import de.rwth.matchday.player.port.out.DeleteTeamPort;
import de.rwth.matchday.player.port.out.LoadTeamPort;
import de.rwth.matchday.player.port.out.UpdateTeamPort;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Repository
@Profile("mysql")
@Transactional
public class TeamPersistenceAdapter implements LoadTeamPort, UpdateTeamPort, DeleteTeamPort {
    private final TeamJpaRepository repository;

    @Override
    public Team deleteTeam(TeamId id) {
        TeamJpaEntity entity = matchGetterHelper(id);
        Team deleted = TeamMapper.mapToDomainEntity(entity);
        repository.delete(entity);
        return deleted;
    }

    @Override
    public ConcurrentMap<TeamId, Team> loadTeams() {
        return repository.findAll().stream().collect(Collectors.toConcurrentMap(e -> new TeamId(e.getId()), TeamMapper::mapToDomainEntity));

    }

    @Override
    public Team loadTeam(TeamId id) {
        TeamJpaEntity entity = matchGetterHelper(id);
        return TeamMapper.mapToDomainEntity(entity);
    }

    @Override
    public TeamId saveTeam(Team team) {
        TeamJpaEntity entity = TeamMapper.mapToJpaEntity(team);
        Team saved = TeamMapper.mapToDomainEntity(repository.save(entity));
        return saved.getId();
    }
    // helper functions -------------------------

    private TeamJpaEntity matchGetterHelper(TeamId id) {
        return repository.findById(id.teamId())
                .orElseThrow(() -> new TeamNotFoundException(id));
    }
}
