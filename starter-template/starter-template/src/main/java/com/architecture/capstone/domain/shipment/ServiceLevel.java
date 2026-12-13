package com.architecture.capstone.domain.shipment;

/** Product the customer buys. Each level carries its own acceptance limits. */
public enum ServiceLevel {
    /** Road network, 3-5 business days. Parcels up to 31.5 kg. */
    STANDARD(Weight.ofKilograms("31.5"), Weight.ZERO),
    /** Air/priority network, next business day. Parcels up to 31.5 kg. */
    EXPRESS(Weight.ofKilograms("31.5"), Weight.ZERO),
    /** Palletised freight. Pieces up to 1000 kg, minimum 30 kg chargeable per shipment. */
    FREIGHT(Weight.ofKilograms("1000"), Weight.ofKilograms("30"));

    private final Weight maxParcelWeight;
    private final Weight minShipmentChargeableWeight;

    ServiceLevel(Weight maxParcelWeight, Weight minShipmentChargeableWeight) {
        this.maxParcelWeight = maxParcelWeight;
        this.minShipmentChargeableWeight = minShipmentChargeableWeight;
    }

    public Weight maxParcelWeight() {
        return maxParcelWeight;
    }

    public Weight minShipmentChargeableWeight() {
        return minShipmentChargeableWeight;
    }

    public boolean accepts(Parcel parcel) {
        return !parcel.actualWeight().isGreaterThan(maxParcelWeight);
    }
}
