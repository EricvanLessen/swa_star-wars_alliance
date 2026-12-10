package de.rwth.matchday.match.adapter.out.persistence.mysql;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MatchJpaRepository extends JpaRepository<MatchJpaEntity, UUID> {

}
