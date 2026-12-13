package mn.num.sad.car.application;

import mn.num.sad.car.domain.event.CarEventListener;
import mn.num.sad.car.domain.exception.CarException;
import mn.num.sad.car.domain.mode.DrivingMode;
import mn.num.sad.car.domain.vehicle.Car;
import mn.num.sad.car.domain.vehicle.CarBuilder;
import mn.num.sad.car.domain.vehicle.CarType;

import java.util.List;

/**
 * APPLICATION LAYER facade (GRASP Controller). The console UI talks only to
 * this class. Dependencies are injected through the constructor (DIP) -
 * the service never does "new InMemoryCarRepository()".
 */
public class GarageService {

    private final CarRepository repository;
    private final TripSimulator tripSimulator;
    private final List<CarEventListener> defaultListeners;

    public GarageService(CarRepository repository, TripSimulator tripSimulator,
                         List<CarEventListener> defaultListeners) {
        this.repository = repository;
        this.tripSimulator = tripSimulator;
        this.defaultListeners = List.copyOf(defaultListeners);
    }

    public Car registerCar(CarType type, String brand, String model, int year, String color) {
        Car car = new CarBuilder(type).brand(brand).model(model).year(year).color(color).build();
        return register(car);
    }

    public Car register(Car car) {
        defaultListeners.forEach(car::addListener);
        repository.save(car);
        return car;
    }

    public List<Car> listCars() {
        return repository.findAll();
    }

    public Car getCar(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new CarException("No car with id " + id));
    }

    public double refill(String id, double amount) {
        return getCar(id).refill(amount);
    }

    public TripReport takeTrip(String id, double km, DrivingMode mode, int cruiseSpeedKmh) {
        return tripSimulator.simulate(getCar(id), km, mode, cruiseSpeedKmh);
    }

    public double totalFleetOdometerKm() {
        return repository.findAll().stream().mapToDouble(Car::odometerKm).sum();
    }
}
