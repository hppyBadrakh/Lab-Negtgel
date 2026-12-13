package mn.edu.num.sad.car;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Машин — диаграммын төв класс.
 *
 * <ul>
 *   <li>Vehicle-ээс удамшина            → Inheritance  (Vehicle &lt;|-- Car)</li>
 *   <li>Drivable-г хэрэгжүүлнэ           → Realization  (Drivable &lt;|.. Car)</li>
 *   <li>Engine, 4 Wheel-ийг өөрөө үүсгэнэ → Composition  (Car *-- Engine / Wheel)</li>
 *   <li>Driver-т заалт хадгална          → Association  (Car --&gt; Driver)</li>
 *   <li>FuelStation-г параметрээр авна   → Dependency   (Car ..&gt; FuelStation)</li>
 * </ul>
 */
public class Car extends Vehicle implements Drivable {

    private final Engine engine;                       // composition
    private final Map<WheelPosition, Wheel> wheels;    // composition (4)
    private Driver driver;                             // association 0..1
    private int mileageKm;
    private double fuelLevelLiters;

    public Car(String vin, String brand, int year,
               String engineNumber, int horsepower, FuelType fuelType, int wheelSizeInch) {
        super(vin, brand, year);
        // Composition: эд ангиудыг Car өөрөө үүсгэж, амьдралын мөчлөгийг нь эзэмшинэ.
        this.engine = new Engine(engineNumber, horsepower, fuelType);
        this.wheels = new EnumMap<>(WheelPosition.class);
        for (WheelPosition p : WheelPosition.values()) {
            wheels.put(p, new Wheel(p, wheelSizeInch));
        }
    }

    @Override
    public void start() {
        if (driver == null) {
            throw new IllegalStateException("Cannot start a car without a driver");
        }
        engine.start();
    }

    @Override
    public void stop() {
        engine.stop();
    }

    /** Машиныг явуулж гүйлтийг нэмэгдүүлнэ. */
    public void drive(int km) {
        if (!engine.isRunning()) {
            throw new IllegalStateException("Engine is not running");
        }
        if (km <= 0) {
            throw new IllegalArgumentException("Distance must be positive");
        }
        mileageKm += km;
    }

    /**
     * Dependency: FuelStation нь зөвхөн энэ аргын хүрээнд ашиглагдана.
     * @return төлөх дүн (₮)
     */
    public long refuel(FuelStation station, double liters) {
        if (station.getFuelType() != engine.getFuelType()) {
            throw new IllegalArgumentException(
                "Fuel mismatch: engine needs " + engine.getFuelType()
                + " but station supplies " + station.getFuelType());
        }
        long cost = station.fill(liters);
        fuelLevelLiters += liters;
        return cost;
    }

    void assignDriver(Driver driver) { this.driver = driver; }

    public Engine getEngine()                      { return engine; }
    public Map<WheelPosition, Wheel> getWheels()   { return Collections.unmodifiableMap(wheels); }
    public Driver getDriver()                      { return driver; }
    public int getMileageKm()                      { return mileageKm; }
    public double getFuelLevelLiters()             { return fuelLevelLiters; }
}
