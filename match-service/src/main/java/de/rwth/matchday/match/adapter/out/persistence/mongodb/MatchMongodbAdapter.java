package de.rwth.matchday.match.adapter.out.persistence.mongodb;

import de.rwth.matchday.match.adapter.out.persistence.mysql.MatchJpaEntity;
import de.rwth.matchday.match.application.exception.MatchNotFoundException;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;
import de.rwth.matchday.match.port.out.DeleteMatchPort;
import de.rwth.matchday.match.port.out.LoadMatchPort;
import de.rwth.matchday.match.port.out.UpdateMatchPort;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;
@RequiredArgsConstructor
@Component
@Primary
@Profile("mongodb")
@Repository
public class MatchMongodbAdapter implements LoadMatchPort, UpdateMatchPort, DeleteMatchPort {

    private final MatchMongoRepository repository;
    @Override
    public Match deleteMatch(MatchId id) {
        MatchDocument matchDocument = matchGetterHelper(id);
        repository.delete(matchDocument);
        return MatchMapper.mapToDomainEntity(matchDocument);
    }

    @Override
    public Match loadMatch(MatchId id) {
        return MatchMapper.mapToDomainEntity(matchGetterHelper(id));
    }

    @Override
    public ConcurrentMap<MatchId, Match> loadMatches() {
         return repository.findAll().stream().collect(Collectors.toConcurrentMap(d -> new MatchId(d.id()), de.rwth.matchday.match.adapter.out.persistence.mongodb.MatchMapper::mapToDomainEntity));
    }

    @Override
    public MatchId saveMatch(Match Match) {
        MatchDocument entity = de.rwth.matchday.match.adapter.out.persistence.mongodb.MatchMapper.mapToDocumentEntity(Match);
        Match saved = de.rwth.matchday.match.adapter.out.persistence.mongodb.MatchMapper.mapToDomainEntity(repository.save(entity));
        return saved.getId();
    }
    private MatchDocument matchGetterHelper(MatchId id) {
         return repository.findById(id.matchId()).orElseThrow(() -> new MatchNotFoundException(id));

    }
}
