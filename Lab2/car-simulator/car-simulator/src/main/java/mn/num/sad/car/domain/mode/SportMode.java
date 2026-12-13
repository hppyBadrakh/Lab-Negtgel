package mn.num.sad.car.domain.mode;

public class SportMode implements DrivingMode {
    @Override public String name() { return "SPORT"; }
    @Override public int adjustAcceleration(int requestedKmh) { return (int) Math.round(requestedKmh * 1.4); }
    @Override public double consumptionFactor() { return 1.3; }
}
