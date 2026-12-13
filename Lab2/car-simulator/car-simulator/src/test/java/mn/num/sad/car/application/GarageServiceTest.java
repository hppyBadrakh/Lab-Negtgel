package mn.num.sad.car.application;

import mn.num.sad.car.domain.exception.CarException;
import mn.num.sad.car.domain.mode.NormalMode;
import mn.num.sad.car.domain.vehicle.Car;
import mn.num.sad.car.domain.vehicle.CarType;
import mn.num.sad.car.infrastructure.EventLog;
import mn.num.sad.car.infrastructure.InMemoryCarRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GarageServiceTest {

    private GarageService garage;
    private EventLog log;

    @BeforeEach
    void setUp() {
        // Arrange: inject collaborators (DIP makes this trivial to test)
        log = new EventLog();
        garage = new GarageService(new InMemoryCarRepository(), new TripSimulator(), List.of(log));
    }

    @Test
    void registeredCarsAreListedAndFindable() {
        Car a = garage.registerCar(CarType.SEDAN, "Toyota", "Corolla", 2022, "Silver");
        Car b = garage.registerCar(CarType.ELECTRIC, "Hyundai", "Ioniq 5", 2023, "Blue");
        assertEquals(List.of(a, b), garage.listCars());
        assertSame(b, garage.getCar(b.id()));
        assertThrows(CarException.class, () -> garage.getCar("NOPE"));
    }

    @Test
    void completedTripLeavesCarStoppedAndUpdatesOdometer() {
        Car car = garage.registerCar(CarType.SEDAN, "Toyota", "Corolla", 2022, "Silver");
        TripReport report = garage.takeTrip(car.id(), 120, new NormalMode(), 90);
        assertTrue(report.completed());
        assertEquals(120, car.odometerKm(), 1e-6);
        assertEquals(0, car.speedKmh());
        assertFalse(car.isRunning());
        assertEquals(8.4, report.energyUsed(), 1e-6);   // 120 km * 7 L/100 km
    }

    @Test
    void tripStopsEarlyWhenEnergyRunsOut() {
        Car ev = garage.registerCar(CarType.ELECTRIC, "Hyundai", "Ioniq 5", 2023, "Blue"); // 75 kWh, 16/100
        TripReport report = garage.takeTrip(ev.id(), 1000, new NormalMode(), 100);
        assertFalse(report.completed());
        assertEquals(468.75, report.drivenKm(), 0.01);
        assertEquals(0, ev.engine().storage().level(), 1e-6);
    }
}
