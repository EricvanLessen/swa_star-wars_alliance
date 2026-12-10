package de.rwth.matchday.player.adapter.out.persistence.mysql.team;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TeamJpaRepository extends JpaRepository<TeamJpaEntity, UUID> {
}
