package com.architecture.capstone.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

@Embeddable
public class ParcelEmbeddable {

    @Column(name = "parcel_id", nullable = false)
    private UUID parcelId;

    @Column(name = "weight_kg", nullable = false, precision = 10, scale = 3)
    private BigDecimal weightKg;

    @Column(name = "length_cm", nullable = false)
    private int lengthCm;

    @Column(name = "width_cm", nullable = false)
    private int widthCm;

    @Column(name = "height_cm", nullable = false)
    private int heightCm;

    @Column(name = "description", length = 200)
    private String description;

    protected ParcelEmbeddable() {
    }

    public ParcelEmbeddable(UUID parcelId, BigDecimal weightKg, int lengthCm, int widthCm, int heightCm, String description) {
        this.parcelId = parcelId;
        this.weightKg = weightKg;
        this.lengthCm = lengthCm;
        this.widthCm = widthCm;
        this.heightCm = heightCm;
        this.description = description;
    }

    public UUID getParcelId() { return parcelId; }
    public BigDecimal getWeightKg() { return weightKg; }
    public int getLengthCm() { return lengthCm; }
    public int getWidthCm() { return widthCm; }
    public int getHeightCm() { return heightCm; }
    public String getDescription() { return description; }
}
