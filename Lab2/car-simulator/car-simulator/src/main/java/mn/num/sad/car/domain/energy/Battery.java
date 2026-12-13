package mn.num.sad.car.domain.energy;

/** INHERITANCE: a Battery is-an EnergyStorage measured in kWh. */
public class Battery extends EnergyStorage {

    public Battery(double capacityKwh, double initialKwh) {
        super(capacityKwh, initialKwh);
    }

    @Override
    public String unit() {
        return "kWh";
    }

    @Override
    public String refillVerb() {
        return "Charged";
    }
}
