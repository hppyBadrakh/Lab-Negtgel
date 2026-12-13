package mn.edu.num.sad.car;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Зогсоол / гараж. Машинуудыг "агуулдаг" ч машинууд гаднаас ирж,
 * гаражийг хаахад устахгүй.
 * →  UML: Aggregation (Garage "1" o-- "0..*" Car)
 */
public class Garage {

    private final String name;
    private final int capacity;
    private final List<Car> cars = new ArrayList<>();

    public Garage(String name, int capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    public boolean park(Car car) {
        if (cars.size() >= capacity || cars.contains(car)) {
            return false;
        }
        return cars.add(car);
    }

    public boolean release(Car car) {
        return cars.remove(car);
    }

    public List<Car> getCars() { return Collections.unmodifiableList(cars); }
    public String getName()    { return name; }
    public int getCapacity()   { return capacity; }
}
