package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.event.CarEventType;
import mn.num.sad.car.domain.exception.CargoOverloadException;

import java.util.Locale;

public class PickupTruck extends Car implements CargoCarrier {

    private static final double DEFAULT_PAYLOAD_KG = 1000;

    private final double payloadCapacityKg;
    private double currentLoadKg;

    PickupTruck(CarSpec spec) {
        super(spec);
        this.payloadCapacityKg = DEFAULT_PAYLOAD_KG;
    }

    @Override public int maxSpeed() { return 160; }
    @Override protected int maxAccelerationStep() { return 15; }
    @Override public String category() { return "Pickup"; }

    @Override
    public void load(double kg) {
        if (kg <= 0) throw new IllegalArgumentException("kg must be positive");
        double free = payloadCapacityKg - currentLoadKg;
        if (kg > free) throw new CargoOverloadException(kg, free);
        currentLoadKg += kg;
        publish(CarEventType.CARGO_CHANGED, String.format(Locale.US, "Loaded %.0f kg (total %.0f kg)", kg, currentLoadKg));
    }

    @Override
    public void unload(double kg) {
        if (kg <= 0) throw new IllegalArgumentException("kg must be positive");
        currentLoadKg = Math.max(0, currentLoadKg - kg);
        publish(CarEventType.CARGO_CHANGED, String.format(Locale.US, "Unloaded %.0f kg (total %.0f kg)", kg, currentLoadKg));
    }

    @Override public double currentLoadKg() { return currentLoadKg; }
    @Override public double payloadCapacityKg() { return payloadCapacityKg; }

    /** A full load raises consumption by up to 50 %. */
    @Override
    protected double extraConsumptionFactor() {
        return 1.0 + 0.5 * (currentLoadKg / payloadCapacityKg);
    }

    @Override
    public String describe() {
        return super.describe() + String.format(Locale.US, " | cargo %.0f/%.0f kg", currentLoadKg, payloadCapacityKg);
    }
}
