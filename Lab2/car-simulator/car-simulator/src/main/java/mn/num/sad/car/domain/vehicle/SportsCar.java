package mn.num.sad.car.domain.vehicle;

/** A Car that is also Convertible (a class can implement several interfaces). */
public class SportsCar extends Car implements Convertible {

    private boolean roofOpen;

    SportsCar(CarSpec spec) {
        super(spec);
    }

    @Override public int maxSpeed() { return 300; }
    @Override protected int maxAccelerationStep() { return 45; }
    @Override public String category() { return "SportsCar"; }

    @Override
    public void openRoof() {
        if (speedKmh() > 30) {
            throw new IllegalStateException("Slow down below 30 km/h to open the roof.");
        }
        roofOpen = true;
    }

    @Override
    public void closeRoof() {
        roofOpen = false;
    }

    @Override
    public boolean isRoofOpen() {
        return roofOpen;
    }

    @Override
    public String describe() {
        return super.describe() + " | roof " + (roofOpen ? "OPEN" : "closed");
    }
}
