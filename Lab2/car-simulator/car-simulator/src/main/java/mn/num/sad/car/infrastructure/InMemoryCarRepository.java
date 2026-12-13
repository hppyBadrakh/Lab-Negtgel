package mn.num.sad.car.infrastructure;

import mn.num.sad.car.application.CarRepository;
import mn.num.sad.car.domain.vehicle.Car;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Infrastructure detail: keeps cars in a map. Could be replaced by a JDBC version. */
public class InMemoryCarRepository implements CarRepository {

    private final Map<String, Car> cars = new LinkedHashMap<>();

    @Override
    public void save(Car car) {
        cars.put(car.id(), car);
    }

    @Override
    public Optional<Car> findById(String id) {
        return Optional.ofNullable(cars.get(id));
    }

    @Override
    public List<Car> findAll() {
        return List.copyOf(cars.values());   // callers cannot modify our internal map
    }

    @Override
    public boolean deleteById(String id) {
        return cars.remove(id) != null;
    }
}
