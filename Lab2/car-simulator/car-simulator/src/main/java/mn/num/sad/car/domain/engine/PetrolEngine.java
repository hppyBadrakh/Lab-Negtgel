package mn.num.sad.car.domain.engine;

import mn.num.sad.car.domain.energy.FuelTank;
import mn.num.sad.car.domain.energy.FuelType;

public class PetrolEngine extends AbstractEngine {

    public PetrolEngine(int powerHp, double litresPer100Km, FuelTank tank) {
        super(powerHp, litresPer100Km, requireFuel(tank));
    }

    private static FuelTank requireFuel(FuelTank tank) {
        if (tank.fuelType() != FuelType.PETROL) {
            throw new IllegalArgumentException("PetrolEngine needs a PETROL tank");
        }
        return tank;
    }

    @Override
    protected String startSound() {
        return "Vroom!";
    }

    @Override
    public String name() {
        return "Petrol engine";
    }
}
