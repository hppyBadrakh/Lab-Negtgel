package mn.num.sad.car.domain.vehicle;

/**
 * Small, focused interface (Interface Segregation): only what EVERY vehicle can do.
 */
public interface Drivable {
    String start();
    void stop();
    void accelerate(int kmh);
    void brake(int kmh);
    void drive(double km);
}
