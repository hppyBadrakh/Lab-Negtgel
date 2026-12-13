package mn.num.sad.car.domain.engine;

import mn.num.sad.car.domain.energy.EnergyStorage;

/**
 * INTERFACE / ABSTRACTION. A Car depends on this abstraction, never on a
 * concrete engine (Dependency Inversion). New engine kinds can be added
 * without touching Car (Open/Closed).
 */
public interface Engine {

    /** Starts the engine and returns the sound it makes. */
    String start();

    void stop();

    boolean isRunning();

    int powerHp();

    /** Energy needed for 100 km in the storage's unit (L or kWh). */
    double consumptionPer100Km();

    EnergyStorage storage();

    String name();
}
