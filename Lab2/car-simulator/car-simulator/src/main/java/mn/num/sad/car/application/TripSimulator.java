package mn.num.sad.car.application;

import mn.num.sad.car.domain.energy.EnergyStorage;
import mn.num.sad.car.domain.mode.DrivingMode;
import mn.num.sad.car.domain.vehicle.Car;

/**
 * Application service that runs a whole trip using only the public Car API.
 * Works for EVERY Car subclass without knowing which one it is (polymorphism + LSP).
 */
public class TripSimulator {

    private static final double SEGMENT_KM = 10.0;

    public TripReport simulate(Car car, double distanceKm, DrivingMode mode, int cruiseSpeedKmh) {
        if (distanceKm <= 0) throw new IllegalArgumentException("distance must be positive");
        EnergyStorage storage = car.engine().storage();
        double levelBefore = storage.level();
        int cruise = Math.min(cruiseSpeedKmh, car.maxSpeed());

        car.setDrivingMode(mode);
        if (!car.isRunning()) {
            car.start();
        }
        reachSpeed(car, cruise);

        double driven = 0;
        while (driven + 1e-9 < distanceKm) {
            double segment = Math.min(SEGMENT_KM, distanceKm - driven);
            if (car.energyNeededFor(segment) > storage.level()) {
                double possible = storage.level() / car.energyNeededFor(1.0);
                if (possible >= 0.1) {
                    car.drive(possible);
                    driven += possible;
                }
                break;
            }
            car.drive(segment);
            driven += segment;
        }

        car.brake(car.speedKmh());
        car.stop();
        return new TripReport(car.label(), mode.name(), cruise, distanceKm, driven,
                levelBefore - storage.level(), storage.unit(), storage.percentage());
    }

    private void reachSpeed(Car car, int target) {
        while (car.speedKmh() < target) {
            car.accelerate(target - car.speedKmh());
        }
        if (car.speedKmh() > target) {
            car.brake(car.speedKmh() - target);
        }
    }
}
