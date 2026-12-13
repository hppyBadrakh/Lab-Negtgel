package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.engine.ElectricMotor;

public class ElectricCar extends Car {

    ElectricCar(CarSpec spec) {
        super(requireElectric(spec));
    }

    /** Invariant protected at construction time: an ElectricCar must have an ElectricMotor. */
    private static CarSpec requireElectric(CarSpec spec) {
        if (!(spec.engine() instanceof ElectricMotor)) {
            throw new IllegalArgumentException("An ElectricCar needs an ElectricMotor");
        }
        return spec;
    }

    @Override public int maxSpeed() { return 220; }
    @Override protected int maxAccelerationStep() { return 40; }   // instant torque
    @Override public String category() { return "Electric"; }
}
