package com.architecture.capstone.domain.port;

import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import java.util.Optional;

/**
 * Outbound (driven) port: persistence of whole aggregates. One aggregate = one consistency boundary = one
 * transaction. Implementations must apply optimistic concurrency using {@link Shipment#version()}.
 */
public interface ShipmentRepositoryPort {
    void save(Shipment shipment);

    Optional<Shipment> findById(ShipmentId id);

    Optional<Shipment> findByTrackingNumber(TrackingNumber trackingNumber);
}
