package mn.num.sad.car.domain.mode;

/**
 * STRATEGY pattern. The car delegates "how hard do I accelerate and how much
 * energy do I burn" to an interchangeable object. Adding a new mode = adding a
 * new class; Car never changes (Open/Closed Principle).
 */
public interface DrivingMode {

    String name();

    /** Turns the requested speed increase into the actual one. */
    int adjustAcceleration(int requestedKmh);

    /** Multiplier applied to the engine's base consumption. */
    double consumptionFactor();
}
