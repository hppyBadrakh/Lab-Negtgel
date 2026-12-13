package mn.num.sad.car.domain.energy;

/** INHERITANCE: a FuelTank is-an EnergyStorage measured in litres. */
public class FuelTank extends EnergyStorage {

    private final FuelType fuelType;

    public FuelTank(FuelType fuelType, double capacityLitres, double initialLitres) {
        super(capacityLitres, initialLitres);
        this.fuelType = fuelType;
    }

    public FuelType fuelType() {
        return fuelType;
    }

    @Override
    public String unit() {
        return "L";
    }

    @Override
    public String refillVerb() {
        return "Refuelled with " + fuelType.name().toLowerCase();
    }
}
