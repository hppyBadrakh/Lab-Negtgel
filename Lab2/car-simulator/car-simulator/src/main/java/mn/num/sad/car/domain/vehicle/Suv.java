package mn.num.sad.car.domain.vehicle;

public class Suv extends Car {

    private boolean allWheelDrive = true;

    Suv(CarSpec spec) {
        super(spec);
    }

    @Override public int maxSpeed() { return 180; }
    @Override protected int maxAccelerationStep() { return 18; }
    @Override public String category() { return "SUV"; }

    public boolean isAllWheelDrive() { return allWheelDrive; }

    public void setAllWheelDrive(boolean enabled) { this.allWheelDrive = enabled; }

    /** 4x4 costs a little more energy. */
    @Override
    protected double extraConsumptionFactor() {
        return allWheelDrive ? 1.1 : 1.0;
    }

    @Override
    public String describe() {
        return super.describe() + " | " + (allWheelDrive ? "AWD" : "2WD");
    }
}
