package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.energy.Battery;
import mn.num.sad.car.domain.energy.FuelTank;
import mn.num.sad.car.domain.energy.FuelType;
import mn.num.sad.car.domain.engine.ElectricMotor;
import mn.num.sad.car.domain.engine.PetrolEngine;
import mn.num.sad.car.domain.event.CarEventType;
import mn.num.sad.car.domain.exception.CarException;
import mn.num.sad.car.domain.exception.CargoOverloadException;
import mn.num.sad.car.domain.exception.EngineNotRunningException;
import mn.num.sad.car.domain.exception.InsufficientEnergyException;
import mn.num.sad.car.domain.mode.EcoMode;
import mn.num.sad.car.domain.mode.SportMode;
import mn.num.sad.car.infrastructure.EventLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class CarTest {

    private Car car(CarType type) {
        return new CarBuilder(type).brand("Test").model(type.name()).build();
    }

    @Test
    void cannotAccelerateWithEngineOff() {
        Car sedan = car(CarType.SEDAN);
        assertThrows(EngineNotRunningException.class, () -> sedan.accelerate(20));
        assertEquals(0, sedan.speedKmh());
    }

    /** Liskov: EVERY subtype keeps the base-class contract "speed never exceeds maxSpeed". */
    @ParameterizedTest
    @EnumSource(CarType.class)
    void speedNeverExceedsMaxSpeed(CarType type) {
        Car c = car(type);
        c.setDrivingMode(new SportMode());
        c.start();
        for (int i = 0; i < 50; i++) c.accelerate(100);
        assertEquals(c.maxSpeed(), c.speedKmh());
    }

    @ParameterizedTest
    @EnumSource(CarType.class)
    void brakingNeverGoesBelowZero(CarType type) {
        Car c = car(type);
        c.start();
        c.accelerate(10);
        c.brake(500);
        assertEquals(0, c.speedKmh());
    }

    @Test
    void sportModeAcceleratesFasterAndBurnsMoreThanEco() {
        Car eco = car(CarType.SPORTS);
        eco.setDrivingMode(new EcoMode());
        eco.start();
        eco.accelerate(40);

        Car sport = car(CarType.SPORTS);
        sport.setDrivingMode(new SportMode());
        sport.start();
        sport.accelerate(40);

        assertTrue(sport.speedKmh() > eco.speedKmh());
        assertTrue(sport.energyNeededFor(100) > eco.energyNeededFor(100));
    }

    @Test
    void drivingConsumesFuelAndIncreasesOdometer() {
        Car sedan = car(CarType.SEDAN);          // 7 L / 100 km, 50 L tank
        sedan.start();
        sedan.accelerate(20);
        sedan.drive(100);
        assertEquals(100, sedan.odometerKm(), 1e-9);
        assertEquals(43, sedan.engine().storage().level(), 1e-9);
    }

    @Test
    void cannotDriveFurtherThanTheEnergyAllows() {
        Car sedan = new CarBuilder(CarType.SEDAN).brand("T").model("Low")
                .engine(new PetrolEngine(100, 10, new FuelTank(FuelType.PETROL, 40, 1))).build();
        sedan.start();
        sedan.accelerate(20);
        assertThrows(InsufficientEnergyException.class, () -> sedan.drive(50));
        assertEquals(0, sedan.odometerKm());
    }

    @Test
    void cannotStopEngineWhileMoving() {
        Car c = car(CarType.SEDAN);
        c.start();
        c.accelerate(20);
        assertThrows(CarException.class, c::stop);
    }

    @Test
    void refillIsCappedAtCapacityAndChargingWorksForElectric() {
        Car ev = new CarBuilder(CarType.ELECTRIC).brand("H").model("EV")
                .engine(new ElectricMotor(200, 15, new Battery(60, 10))).build();
        double accepted = ev.refill(100);
        assertEquals(50, accepted, 1e-9);
        assertEquals(100, ev.engine().storage().percentage(), 1e-9);
        assertEquals("kWh", ev.engine().storage().unit());
    }

    @Test
    void electricCarRejectsCombustionEngine() {
        CarBuilder builder = new CarBuilder(CarType.ELECTRIC).brand("X").model("Y")
                .engine(new PetrolEngine(100, 7, new FuelTank(FuelType.PETROL, 40, 40)));
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void builderRequiresBrandAndModel() {
        assertThrows(IllegalStateException.class, () -> new CarBuilder(CarType.SUV).model("x").build());
    }

    @Test
    void factoryCreatesTheRightSubclass() {
        assertInstanceOf(Sedan.class, car(CarType.SEDAN));
        assertInstanceOf(SportsCar.class, car(CarType.SPORTS));
        assertInstanceOf(Suv.class, car(CarType.SUV));
        assertInstanceOf(ElectricCar.class, car(CarType.ELECTRIC));
        assertInstanceOf(PickupTruck.class, car(CarType.PICKUP));
    }

    @Test
    void cargoIncreasesConsumptionAndOverloadIsRejected() {
        PickupTruck truck = (PickupTruck) car(CarType.PICKUP);
        double empty = truck.energyNeededFor(100);
        truck.load(1000);
        assertEquals(empty * 1.5, truck.energyNeededFor(100), 1e-9);
        assertThrows(CargoOverloadException.class, () -> truck.load(1));
    }

    @Test
    void convertibleRoofOnlyOpensAtLowSpeed() {
        SportsCar supra = (SportsCar) car(CarType.SPORTS);
        supra.start();
        supra.accelerate(45);
        assertThrows(IllegalStateException.class, supra::openRoof);
        supra.brake(45);
        supra.openRoof();
        assertTrue(supra.isRoofOpen());
    }

    @Test
    void observersReceiveEventsIncludingOneLowEnergyWarning() {
        Car sedan = car(CarType.SEDAN);   // 50 L, 7 L/100 km -> ~714 km range
        EventLog log = new EventLog();
        sedan.addListener(log);
        sedan.start();
        sedan.accelerate(20);
        for (int i = 0; i < 65; i++) sedan.drive(10);   // 650 km -> 4.5 L left (9 %)
        assertEquals(1, log.count(CarEventType.ENGINE_STARTED));
        assertEquals(65, log.count(CarEventType.DISTANCE_DRIVEN));
        assertEquals(1, log.count(CarEventType.LOW_ENERGY));
    }
}
