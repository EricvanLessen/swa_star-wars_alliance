package de.rwth.matchday.notification.adapter.out.persistence.jpa;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPlayerContactRepository
        extends JpaRepository<PlayerContactJpaEntity, UUID> {
}