package mn.num.sad.car.domain.engine;

import mn.num.sad.car.domain.energy.FuelTank;
import mn.num.sad.car.domain.energy.FuelType;

public class DieselEngine extends AbstractEngine {

    public DieselEngine(int powerHp, double litresPer100Km, FuelTank tank) {
        super(powerHp, litresPer100Km, requireDiesel(tank));
    }

    private static FuelTank requireDiesel(FuelTank tank) {
        if (tank.fuelType() != FuelType.DIESEL) {
            throw new IllegalArgumentException("DieselEngine needs a DIESEL tank");
        }
        return tank;
    }

    @Override
    protected String startSound() {
        return "Brrr-rum-rum (diesel clatter)";
    }

    @Override
    public String name() {
        return "Diesel engine";
    }
}
