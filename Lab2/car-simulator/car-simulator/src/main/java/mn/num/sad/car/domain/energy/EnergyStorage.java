package mn.num.sad.car.domain.energy;

import mn.num.sad.car.domain.exception.InsufficientEnergyException;

import java.util.Locale;

/**
 * ABSTRACTION + ENCAPSULATION.
 * Something that stores energy (a fuel tank or a battery). The level can only
 * change through consume() and refill(), which protect the invariant
 * 0 <= level <= capacity.
 */
public abstract class EnergyStorage {

    private final double capacity;
    private double level;

    protected EnergyStorage(double capacity, double initialLevel) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        if (initialLevel < 0 || initialLevel > capacity) {
            throw new IllegalArgumentException("initial level must be between 0 and capacity");
        }
        this.capacity = capacity;
        this.level = initialLevel;
    }

    public final double capacity() {
        return capacity;
    }

    public final double level() {
        return level;
    }

    public final double percentage() {
        return level / capacity * 100.0;
    }

    public final boolean isEmpty() {
        return level <= 0.0001;
    }

    /** Removes energy; throws if there is not enough. */
    public final void consume(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
        if (amount > level + 1e-9) {
            throw new InsufficientEnergyException(String.format(Locale.US,
                    "Need %.2f %s but only %.2f %s left.", amount, unit(), level, unit()));
        }
        level = Math.max(0, level - amount);
    }

    /** Adds energy up to the capacity. Returns how much was actually accepted. */
    public final double refill(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
        double accepted = Math.min(amount, capacity - level);
        level += accepted;
        return accepted;
    }

    /** Unit of measurement - "L" for fuel, "kWh" for electricity. */
    public abstract String unit();

    /** Verb used in messages - "Refuelled" or "Charged" (polymorphism). */
    public abstract String refillVerb();

    @Override
    public String toString() {
        return String.format(Locale.US, "%.1f/%.0f %s (%.0f%%)", level, capacity, unit(), percentage());
    }
}
