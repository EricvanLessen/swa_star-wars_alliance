package de.rwth.matchday.match.adapter.out.persistence.mysql;

import de.rwth.matchday.match.application.exception.MatchNotFoundException;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;
import de.rwth.matchday.match.port.out.DeleteMatchPort;
import de.rwth.matchday.match.port.out.LoadMatchPort;
import de.rwth.matchday.match.port.out.UpdateMatchPort;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Repository
@Primary
@Profile("mysql")
@Transactional
public class MatchPersistenceAdapter implements LoadMatchPort, UpdateMatchPort, DeleteMatchPort {
    private final MatchJpaRepository repository;

    @Override
    public Match deleteMatch(MatchId id) {
        MatchJpaEntity entity = matchGetterHelper(id);
        Match deleted = MatchMapper.mapToDomainEntity(entity);
        repository.delete(entity);
        return deleted;
    }

    @Override
    public Match loadMatch(MatchId id) {
        MatchJpaEntity entity = matchGetterHelper(id);
        return MatchMapper.mapToDomainEntity(entity);
    }

    @Override
    public ConcurrentMap<MatchId, Match> loadMatches() {
        return repository.findAll().stream().collect(Collectors.toConcurrentMap(e -> new MatchId(e.getId()), MatchMapper::mapToDomainEntity));
    }

    @Override
    public MatchId saveMatch(Match match) {
        MatchJpaEntity entity = MatchMapper.mapToJpaEntity(match);
        Match saved = MatchMapper.mapToDomainEntity(repository.save(entity));
        return saved.getId();
    }
    // helper functions -------------------------

    private MatchJpaEntity matchGetterHelper(MatchId id) {
        return repository.findById(id.matchId()).orElseThrow(() -> new MatchNotFoundException(id));
    }
}
