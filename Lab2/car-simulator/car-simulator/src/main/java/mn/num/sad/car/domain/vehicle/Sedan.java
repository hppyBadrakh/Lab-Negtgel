package mn.num.sad.car.domain.vehicle;

public class Sedan extends Car {

    Sedan(CarSpec spec) {
        super(spec);
    }

    @Override public int maxSpeed() { return 200; }
    @Override protected int maxAccelerationStep() { return 25; }
    @Override public String category() { return "Sedan"; }
}
