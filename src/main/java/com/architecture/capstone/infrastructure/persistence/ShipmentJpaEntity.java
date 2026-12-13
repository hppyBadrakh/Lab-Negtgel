package com.architecture.capstone.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Persistence model - deliberately separate from the domain {@code Shipment} (ADR-0002). JPA annotations, no-arg
 * constructors and mutable setters stay here, so the domain model can remain immutable-by-default and framework-free.
 */
@Entity
@Table(name = "shipment")
public class ShipmentJpaEntity {

    @Id
    private UUID id;

    @Version
    private Long version;

    @Column(name = "tracking_number", nullable = false, unique = true, length = 13)
    private String trackingNumber;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "service_level", nullable = false, length = 16)
    private String serviceLevel;

    @Column(name = "sender_street", nullable = false, length = 120)
    private String senderStreet;
    @Column(name = "sender_city", nullable = false, length = 80)
    private String senderCity;
    @Column(name = "sender_postal_code", nullable = false, length = 10)
    private String senderPostalCode;
    @Column(name = "sender_country", nullable = false, length = 2)
    private String senderCountry;

    @Column(name = "recipient_street", nullable = false, length = 120)
    private String recipientStreet;
    @Column(name = "recipient_city", nullable = false, length = 80)
    private String recipientCity;
    @Column(name = "recipient_postal_code", nullable = false, length = 10)
    private String recipientPostalCode;
    @Column(name = "recipient_country", nullable = false, length = 2)
    private String recipientCountry;

    @Column(name = "booked_price_amount", precision = 14, scale = 2)
    private BigDecimal bookedPriceAmount;
    @Column(name = "booked_price_currency", length = 3)
    private String bookedPriceCurrency;

    @Column(name = "carrier_code", length = 32)
    private String carrierCode;
    @Column(name = "carrier_reference", length = 64)
    private String carrierReference;
    @Column(name = "carrier_status", length = 32)
    private String carrierStatus;
    @Column(name = "carrier_message", length = 255)
    private String carrierMessage;

    @Column(name = "failed_delivery_attempts", nullable = false)
    private int failedDeliveryAttempts;

    @Column(name = "cancellation_reason", length = 255)
    private String cancellationReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shipment_parcel", joinColumns = @JoinColumn(name = "shipment_id"))
    @OrderColumn(name = "line_no")
    private List<ParcelEmbeddable> parcels = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shipment_tracking_event", joinColumns = @JoinColumn(name = "shipment_id"))
    @OrderColumn(name = "line_no")
    private List<TrackingEventEmbeddable> trackingEvents = new ArrayList<>();

    protected ShipmentJpaEntity() {
    }

    public ShipmentJpaEntity(UUID id) {
        this.id = id;
    }

    // --- getters / setters (persistence model only) ---
    public UUID getId() { return id; }
    public Long getVersion() { return version; }
    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String v) { this.trackingNumber = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getServiceLevel() { return serviceLevel; }
    public void setServiceLevel(String v) { this.serviceLevel = v; }
    public String getSenderStreet() { return senderStreet; }
    public void setSenderStreet(String v) { this.senderStreet = v; }
    public String getSenderCity() { return senderCity; }
    public void setSenderCity(String v) { this.senderCity = v; }
    public String getSenderPostalCode() { return senderPostalCode; }
    public void setSenderPostalCode(String v) { this.senderPostalCode = v; }
    public String getSenderCountry() { return senderCountry; }
    public void setSenderCountry(String v) { this.senderCountry = v; }
    public String getRecipientStreet() { return recipientStreet; }
    public void setRecipientStreet(String v) { this.recipientStreet = v; }
    public String getRecipientCity() { return recipientCity; }
    public void setRecipientCity(String v) { this.recipientCity = v; }
    public String getRecipientPostalCode() { return recipientPostalCode; }
    public void setRecipientPostalCode(String v) { this.recipientPostalCode = v; }
    public String getRecipientCountry() { return recipientCountry; }
    public void setRecipientCountry(String v) { this.recipientCountry = v; }
    public BigDecimal getBookedPriceAmount() { return bookedPriceAmount; }
    public void setBookedPriceAmount(BigDecimal v) { this.bookedPriceAmount = v; }
    public String getBookedPriceCurrency() { return bookedPriceCurrency; }
    public void setBookedPriceCurrency(String v) { this.bookedPriceCurrency = v; }
    public String getCarrierCode() { return carrierCode; }
    public void setCarrierCode(String v) { this.carrierCode = v; }
    public String getCarrierReference() { return carrierReference; }
    public void setCarrierReference(String v) { this.carrierReference = v; }
    public String getCarrierStatus() { return carrierStatus; }
    public void setCarrierStatus(String v) { this.carrierStatus = v; }
    public String getCarrierMessage() { return carrierMessage; }
    public void setCarrierMessage(String v) { this.carrierMessage = v; }
    public int getFailedDeliveryAttempts() { return failedDeliveryAttempts; }
    public void setFailedDeliveryAttempts(int v) { this.failedDeliveryAttempts = v; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String v) { this.cancellationReason = v; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant v) { this.createdAt = v; }
    public List<ParcelEmbeddable> getParcels() { return parcels; }
    public List<TrackingEventEmbeddable> getTrackingEvents() { return trackingEvents; }
}
