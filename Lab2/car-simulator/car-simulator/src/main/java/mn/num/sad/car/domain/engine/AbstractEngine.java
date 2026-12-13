package mn.num.sad.car.domain.engine;

import mn.num.sad.car.domain.energy.EnergyStorage;
import mn.num.sad.car.domain.exception.InsufficientEnergyException;

/**
 * Shared behaviour for all engines (DRY). Subclasses only say what is
 * different: their name and their start-up sound.
 */
public abstract class AbstractEngine implements Engine {

    private final int powerHp;
    private final double consumptionPer100Km;
    private final EnergyStorage storage;   // COMPOSITION: the engine owns its storage
    private boolean running;

    protected AbstractEngine(int powerHp, double consumptionPer100Km, EnergyStorage storage) {
        if (powerHp <= 0 || consumptionPer100Km <= 0) {
            throw new IllegalArgumentException("power and consumption must be positive");
        }
        this.powerHp = powerHp;
        this.consumptionPer100Km = consumptionPer100Km;
        this.storage = storage;
    }

    @Override
    public final String start() {
        if (storage.isEmpty()) {
            throw new InsufficientEnergyException(name() + " cannot start: storage is empty.");
        }
        running = true;
        return startSound();
    }

    @Override
    public final void stop() {
        running = false;
    }

    @Override
    public final boolean isRunning() {
        return running;
    }

    @Override
    public final int powerHp() {
        return powerHp;
    }

    @Override
    public final double consumptionPer100Km() {
        return consumptionPer100Km;
    }

    @Override
    public final EnergyStorage storage() {
        return storage;
    }

    /** Hook for subclasses - POLYMORPHISM. */
    protected abstract String startSound();

    @Override
    public String toString() {
        return name() + " " + powerHp + " hp";
    }
}
