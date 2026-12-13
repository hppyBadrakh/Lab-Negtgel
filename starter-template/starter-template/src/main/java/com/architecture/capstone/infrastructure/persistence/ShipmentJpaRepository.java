package com.architecture.capstone.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository - an implementation detail hidden behind {@code ShipmentRepositoryPort}. */
public interface ShipmentJpaRepository extends JpaRepository<ShipmentJpaEntity, UUID> {
    Optional<ShipmentJpaEntity> findByTrackingNumber(String trackingNumber);
}
