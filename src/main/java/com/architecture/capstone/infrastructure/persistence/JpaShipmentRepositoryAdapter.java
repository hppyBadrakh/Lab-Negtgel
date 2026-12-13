package com.architecture.capstone.infrastructure.persistence;

import com.architecture.capstone.domain.port.ShipmentRepositoryPort;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import java.util.Objects;
import java.util.Optional;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Secondary (driven) adapter implementing the domain's repository port with JPA.
 * Optimistic concurrency: the version read with the aggregate must still be current when saving,
 * otherwise a lost update is prevented with {@link ObjectOptimisticLockingFailureException} (HTTP 409).
 */
@Repository
public class JpaShipmentRepositoryAdapter implements ShipmentRepositoryPort {

    private final ShipmentJpaRepository jpa;
    private final ShipmentPersistenceMapper mapper;

    public JpaShipmentRepositoryAdapter(ShipmentJpaRepository jpa, ShipmentPersistenceMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void save(Shipment shipment) {
        Optional<ShipmentJpaEntity> existing = jpa.findById(shipment.id().value());
        if (existing.isEmpty()) {
            if (shipment.version() != null) {
                throw new ObjectOptimisticLockingFailureException(ShipmentJpaEntity.class, shipment.id().value());
            }
            ShipmentJpaEntity entity = new ShipmentJpaEntity(shipment.id().value());
            mapper.copyToEntity(shipment, entity);
            jpa.save(entity);
            return;
        }
        ShipmentJpaEntity entity = existing.get();
        if (!Objects.equals(entity.getVersion(), shipment.version())) {
            throw new ObjectOptimisticLockingFailureException(ShipmentJpaEntity.class, shipment.id().value());
        }
        mapper.copyToEntity(shipment, entity); // dirty checking flushes + increments @Version at commit
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shipment> findById(ShipmentId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shipment> findByTrackingNumber(TrackingNumber trackingNumber) {
        return jpa.findByTrackingNumber(trackingNumber.value()).map(mapper::toDomain);
    }
}
