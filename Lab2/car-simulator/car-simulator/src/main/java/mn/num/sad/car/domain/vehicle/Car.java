package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.energy.EnergyStorage;
import mn.num.sad.car.domain.engine.Engine;
import mn.num.sad.car.domain.event.CarEvent;
import mn.num.sad.car.domain.event.CarEventListener;
import mn.num.sad.car.domain.event.CarEventType;
import mn.num.sad.car.domain.exception.CarException;
import mn.num.sad.car.domain.exception.EngineNotRunningException;
import mn.num.sad.car.domain.mode.DrivingMode;
import mn.num.sad.car.domain.mode.NormalMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ABSTRACT BASE CLASS of the hierarchy.
 *
 * <ul>
 *   <li>Abstraction - you cannot create "just a Car"; subclasses decide maxSpeed, category ...</li>
 *   <li>Encapsulation - all state is private; speed/odometer only change through methods that
 *       keep the rules (never above maxSpeed, never below 0, engine must be running).</li>
 *   <li>Template Method - accelerate() and drive() are final algorithms that call hooks.</li>
 *   <li>Composition - a Car HAS-AN Engine; Dependency Inversion - it only knows the interface.</li>
 * </ul>
 */
public abstract class Car implements Drivable {

    private static final double LOW_ENERGY_THRESHOLD_PERCENT = 15.0;

    private final String id;
    private final String brand;
    private final String model;
    private final int year;
    private final String color;
    private final Engine engine;

    private int speedKmh;
    private double odometerKm;
    private DrivingMode drivingMode = new NormalMode();
    private boolean lowEnergyWarned;
    private final List<CarEventListener> listeners = new ArrayList<>();

    protected Car(CarSpec spec) {
        if (spec.year() < 1886 || spec.year() > 2030) {
            throw new IllegalArgumentException("unrealistic year: " + spec.year());
        }
        this.id = spec.id();
        this.brand = spec.brand();
        this.model = spec.model();
        this.year = spec.year();
        this.color = spec.color();
        this.engine = spec.engine();
    }

    // ------------------------------------------------------------------ abstract hooks
    /** Top speed of this kind of car. */
    public abstract int maxSpeed();

    /** Largest speed increase per accelerate() call, before the driving mode is applied. */
    protected abstract int maxAccelerationStep();

    /** Human-readable category, e.g. "Sedan". */
    public abstract String category();

    /** Hook: extra consumption multiplier (e.g. cargo weight). Default = none. */
    protected double extraConsumptionFactor() {
        return 1.0;
    }

    // ------------------------------------------------------------------ Drivable
    @Override
    public final String start() {
        String sound = engine.start();
        publish(CarEventType.ENGINE_STARTED, engine.name() + " started: " + sound);
        return sound;
    }

    @Override
    public final void stop() {
        if (speedKmh > 0) {
            throw new CarException(label() + ": brake to 0 km/h before stopping the engine.");
        }
        engine.stop();
        publish(CarEventType.ENGINE_STOPPED, "Engine stopped");
    }

    /** TEMPLATE METHOD: fixed algorithm, variable steps supplied by subclass + strategy. */
    @Override
    public final void accelerate(int requestedKmh) {
        requireRunning();
        if (requestedKmh <= 0) {
            throw new IllegalArgumentException("acceleration must be positive");
        }
        int limited = Math.min(requestedKmh, maxAccelerationStep());   // subclass hook
        int step = drivingMode.adjustAcceleration(limited);             // strategy
        changeSpeed(Math.min(speedKmh + step, maxSpeed()));             // invariant
    }

    @Override
    public final void brake(int kmh) {
        if (kmh <= 0) {
            throw new IllegalArgumentException("braking amount must be positive");
        }
        changeSpeed(Math.max(0, speedKmh - kmh));
    }

    /** Drives a distance at the current speed and burns energy. */
    @Override
    public final void drive(double km) {
        requireRunning();
        if (speedKmh == 0) {
            throw new CarException(label() + ": the car is standing still - accelerate first.");
        }
        if (km <= 0) {
            throw new IllegalArgumentException("distance must be positive");
        }
        engine.storage().consume(energyNeededFor(km));
        odometerKm += km;
        publish(CarEventType.DISTANCE_DRIVEN, String.format(Locale.US,
                "Drove %.1f km at %d km/h - energy left %s", km, speedKmh, engine.storage()));
        checkLowEnergy();
    }

    /** Energy (L or kWh) needed for the given distance in the current state. */
    public final double energyNeededFor(double km) {
        return km * engine.consumptionPer100Km() / 100.0
                * drivingMode.consumptionFactor()
                * extraConsumptionFactor();
    }

    /** Estimated range with the energy left. */
    public final double estimatedRangeKm() {
        return engine.storage().level() / energyNeededFor(1.0);
    }

    /** Refuel or recharge - POLYMORPHIC: the storage decides what "refill" means. */
    public final double refill(double amount) {
        EnergyStorage storage = engine.storage();
        double accepted = storage.refill(amount);
        lowEnergyWarned = false;
        publish(CarEventType.REFILLED, String.format(Locale.US, "%s: +%.1f %s -> %s",
                storage.refillVerb(), accepted, storage.unit(), storage));
        return accepted;
    }

    public final void setDrivingMode(DrivingMode mode) {
        this.drivingMode = java.util.Objects.requireNonNull(mode);
        publish(CarEventType.MODE_CHANGED, "Driving mode -> " + mode.name());
    }

    // ------------------------------------------------------------------ observer
    public final void addListener(CarEventListener listener) {
        listeners.add(listener);
    }

    public final void removeListener(CarEventListener listener) {
        listeners.remove(listener);
    }

    protected final void publish(CarEventType type, String message) {
        CarEvent event = new CarEvent(type, label(), message);
        for (CarEventListener l : List.copyOf(listeners)) {
            l.onEvent(event);
        }
    }

    // ------------------------------------------------------------------ helpers
    private void requireRunning() {
        if (!engine.isRunning()) {
            throw new EngineNotRunningException(label());
        }
    }

    private void changeSpeed(int newSpeed) {
        if (newSpeed != speedKmh) {
            int old = speedKmh;
            speedKmh = newSpeed;
            publish(CarEventType.SPEED_CHANGED, old + " -> " + newSpeed + " km/h ("
                    + drivingMode.name() + ")");
        }
    }

    private void checkLowEnergy() {
        if (!lowEnergyWarned && engine.storage().percentage() < LOW_ENERGY_THRESHOLD_PERCENT) {
            lowEnergyWarned = true;
            publish(CarEventType.LOW_ENERGY, String.format(Locale.US,
                    "LOW ENERGY: %.0f%% left, about %.0f km range",
                    engine.storage().percentage(), estimatedRangeKm()));
        }
    }

    // ------------------------------------------------------------------ read-only getters
    public final String id() { return id; }
    public final String brand() { return brand; }
    public final String model() { return model; }
    public final int year() { return year; }
    public final String color() { return color; }
    public final int speedKmh() { return speedKmh; }
    public final double odometerKm() { return odometerKm; }
    public final DrivingMode drivingMode() { return drivingMode; }
    public final boolean isRunning() { return engine.isRunning(); }
    public final Engine engine() { return engine; }

    public final String label() {
        return id + " " + brand + " " + model;
    }

    /** Overridable description - subclasses add their own details (POLYMORPHISM). */
    public String describe() {
        return String.format(Locale.US, "[%s] %-10s %d %s %s | %s | max %d km/h | %s | range ~%.0f km",
                id, category(), year, brand, model, engine, maxSpeed(), engine.storage(), estimatedRangeKm());
    }

    @Override
    public String toString() {
        return label();
    }
}
