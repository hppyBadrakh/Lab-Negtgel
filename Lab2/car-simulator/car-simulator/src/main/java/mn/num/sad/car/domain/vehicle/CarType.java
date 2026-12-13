package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.energy.Battery;
import mn.num.sad.car.domain.energy.FuelTank;
import mn.num.sad.car.domain.energy.FuelType;
import mn.num.sad.car.domain.engine.DieselEngine;
import mn.num.sad.car.domain.engine.ElectricMotor;
import mn.num.sad.car.domain.engine.Engine;
import mn.num.sad.car.domain.engine.PetrolEngine;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * FACTORY METHOD via enum: every type knows how to create its car and which
 * engine it gets by default. No switch-on-type scattered around the code -
 * a new car type is one new line here plus one new subclass.
 */
public enum CarType {

    SEDAN(Sedan::new,
            () -> new PetrolEngine(150, 7.0, new FuelTank(FuelType.PETROL, 50, 50))),
    SPORTS(SportsCar::new,
            () -> new PetrolEngine(400, 12.0, new FuelTank(FuelType.PETROL, 60, 60))),
    SUV(Suv::new,
            () -> new DieselEngine(200, 9.0, new FuelTank(FuelType.DIESEL, 70, 70))),
    ELECTRIC(ElectricCar::new,
            () -> new ElectricMotor(280, 16.0, new Battery(75, 75))),
    PICKUP(PickupTruck::new,
            () -> new DieselEngine(180, 10.0, new FuelTank(FuelType.DIESEL, 80, 80)));

    private final Function<CarSpec, Car> creator;
    private final Supplier<Engine> defaultEngine;

    CarType(Function<CarSpec, Car> creator, Supplier<Engine> defaultEngine) {
        this.creator = creator;
        this.defaultEngine = defaultEngine;
    }

    Car create(CarSpec spec) {
        return creator.apply(spec);
    }

    Engine defaultEngine() {
        return defaultEngine.get();
    }
}
