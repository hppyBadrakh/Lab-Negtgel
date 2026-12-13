package mn.edu.num.sad.car;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CarTest {

    private Car car;

    @BeforeEach
    void setUp() {
        car = new Car("VIN-001", "Toyota Prius", 2015, "ENG-1", 98, FuelType.HYBRID, 15);
    }

    @Test
    void inheritanceAndRealization() {
        assertInstanceOf(Vehicle.class, car);
        assertInstanceOf(Drivable.class, car);
    }

    @Test
    void compositionCarCreatesEngineAndFourWheels() {
        assertNotNull(car.getEngine());
        assertEquals(4, car.getWheels().size());
        assertThrows(UnsupportedOperationException.class, () -> car.getWheels().clear());
    }

    @Test
    void associationDriverStartsCar() {
        Driver driver = new Driver("LIC-1", "Бат");
        driver.drive(car);
        assertSame(driver, car.getDriver());
        assertTrue(car.getEngine().isRunning());
    }

    @Test
    void cannotStartWithoutDriver() {
        assertThrows(IllegalStateException.class, car::start);
    }

    @Test
    void aggregationCarOutlivesGarage() {
        Garage garage = new Garage("G1", 1);
        assertTrue(garage.park(car));
        assertFalse(garage.park(new Car("VIN-2", "Kia", 2020, "E2", 120, FuelType.GASOLINE, 16)));
        assertTrue(garage.release(car));
        assertNotNull(car.getEngine()); // car still exists after leaving the garage
    }

    @Test
    void dependencyRefuelUsesStationOnlyAsParameter() {
        FuelStation station = new FuelStation("S1", FuelType.HYBRID, 2_500);
        assertEquals(25_000, car.refuel(station, 10));
        assertEquals(10.0, car.getFuelLevelLiters());
    }

    @Test
    void refuelRejectsWrongFuelType() {
        FuelStation diesel = new FuelStation("S2", FuelType.DIESEL, 2_600);
        assertThrows(IllegalArgumentException.class, () -> car.refuel(diesel, 10));
    }

    @Test
    void driveIncreasesMileage() {
        new Driver("LIC-1", "Бат").drive(car);
        car.drive(42);
        assertEquals(42, car.getMileageKm());
    }
}
