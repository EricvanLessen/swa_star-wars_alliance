package de.rwth.matchday.player.adapter.out.persistence.mysql.player;

import de.rwth.matchday.player.application.exception.PlayerNotFoundException;
import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.port.out.DeletePlayerPort;
import de.rwth.matchday.player.port.out.LoadPlayerPort;
import de.rwth.matchday.player.port.out.UpdatePlayerPort;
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
public class PlayerPersistenceAdapter implements LoadPlayerPort, DeletePlayerPort, UpdatePlayerPort {
    private final PlayerJpaRepository repository;


    @Override
    public Player deletePlayer(PlayerId id) {
        PlayerJpaEntity entity = playerGetterHelper(id);
        Player deleted = PlayerMapper.mapToDomainEntity(entity);
        repository.delete(entity);
        return deleted;
    }

    @Override
    public ConcurrentMap<PlayerId, Player> loadPlayers() {
        return repository.findAll().stream().collect(Collectors.toConcurrentMap(e -> new PlayerId(e.getId()), PlayerMapper::mapToDomainEntity));
    }

    @Override
    public Player loadPlayer(PlayerId id) {
        PlayerJpaEntity entity = playerGetterHelper(id);
        return PlayerMapper.mapToDomainEntity(entity);
    }

    @Override
    public PlayerId savePlayer(Player player) {
        PlayerJpaEntity entity = PlayerMapper.mapToJpaEntity(player);
        Player saved = PlayerMapper.mapToDomainEntity(repository.save(entity));
        return saved.getId();
    }

    // helper functions -------------------------

    private PlayerJpaEntity playerGetterHelper(PlayerId id) {
        return repository.findById(id.playerId())
                .orElseThrow(() -> new PlayerNotFoundException(id));
    }
}
