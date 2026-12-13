package mn.num.sad.car.domain.mode;

public class NormalMode implements DrivingMode {
    @Override public String name() { return "NORMAL"; }
    @Override public int adjustAcceleration(int requestedKmh) { return requestedKmh; }
    @Override public double consumptionFactor() { return 1.0; }
}
