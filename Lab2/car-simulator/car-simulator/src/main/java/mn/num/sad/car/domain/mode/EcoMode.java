package mn.num.sad.car.domain.mode;

public class EcoMode implements DrivingMode {
    @Override public String name() { return "ECO"; }
    @Override public int adjustAcceleration(int requestedKmh) { return (int) Math.round(requestedKmh * 0.6); }
    @Override public double consumptionFactor() { return 0.8; }
}
