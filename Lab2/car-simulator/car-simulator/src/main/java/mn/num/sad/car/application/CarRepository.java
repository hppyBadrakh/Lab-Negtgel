package mn.num.sad.car.application;

import mn.num.sad.car.domain.vehicle.Car;

import java.util.List;
import java.util.Optional;

/**
 * REPOSITORY pattern + DEPENDENCY INVERSION. The application layer owns this
 * interface; the infrastructure layer implements it. Swapping in-memory
 * storage for a database later means writing one new class - no service changes.
 */
public interface CarRepository {
    void save(Car car);
    Optional<Car> findById(String id);
    List<Car> findAll();
    boolean deleteById(String id);
}
