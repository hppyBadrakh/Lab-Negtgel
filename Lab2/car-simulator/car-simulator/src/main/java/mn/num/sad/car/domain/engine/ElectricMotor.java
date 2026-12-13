package mn.num.sad.car.domain.engine;

import mn.num.sad.car.domain.energy.Battery;

public class ElectricMotor extends AbstractEngine {

    public ElectricMotor(int powerHp, double kwhPer100Km, Battery battery) {
        super(powerHp, kwhPer100Km, battery);
    }

    @Override
    protected String startSound() {
        return "...silent hum";
    }

    @Override
    public String name() {
        return "Electric motor";
    }
}
