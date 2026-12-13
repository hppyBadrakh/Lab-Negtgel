package mn.num.sad.car.presentation;

import mn.num.sad.car.application.GarageService;
import mn.num.sad.car.application.TripReport;
import mn.num.sad.car.domain.event.CarEventType;
import mn.num.sad.car.domain.exception.CarException;
import mn.num.sad.car.domain.mode.EcoMode;
import mn.num.sad.car.domain.mode.NormalMode;
import mn.num.sad.car.domain.mode.SportMode;
import mn.num.sad.car.domain.vehicle.CargoCarrier;
import mn.num.sad.car.domain.vehicle.Car;
import mn.num.sad.car.domain.vehicle.CarType;
import mn.num.sad.car.domain.vehicle.Convertible;
import mn.num.sad.car.infrastructure.ConsoleDashboard;
import mn.num.sad.car.infrastructure.EventLog;

import java.io.PrintStream;
import java.util.EnumSet;
import java.util.Locale;

/** Scripted walkthrough that shows every OOP concept and pattern, step by step. */
public class DemoScenario {

    private final GarageService garage;
    private final ConsoleDashboard dashboard;
    private final EventLog eventLog;
    private final PrintStream out;

    public DemoScenario(GarageService garage, ConsoleDashboard dashboard, EventLog eventLog, PrintStream out) {
        this.garage = garage;
        this.dashboard = dashboard;
        this.eventLog = eventLog;
        this.out = out;
    }

    public void run() {
        banner("CAR SIMULATOR - OOP & design patterns demo");

        // 1 ------------------------------------------------------------------
        section(1, "Builder + Factory Method: create a garage of 5 different cars");
        Car corolla = garage.registerCar(CarType.SEDAN, "Toyota", "Corolla", 2022, "Silver");
        Car supra = garage.registerCar(CarType.SPORTS, "Toyota", "GR Supra", 2024, "Red");
        Car prado = garage.registerCar(CarType.SUV, "Toyota", "Land Cruiser Prado", 2021, "Black");
        Car ioniq = garage.registerCar(CarType.ELECTRIC, "Hyundai", "Ioniq 5", 2023, "Blue");
        Car hilux = garage.registerCar(CarType.PICKUP, "Toyota", "Hilux", 2020, "White");
        for (Car car : garage.listCars()) {
            out.printf("  built %-34s -> runtime class %s%n", car.label(), car.getClass().getSimpleName());
        }

        // 2 ------------------------------------------------------------------
        section(2, "Polymorphism: one loop, List<Car>, each object answers differently");
        for (Car car : garage.listCars()) {
            out.println("  " + car.describe());
        }

        // 3 ------------------------------------------------------------------
        section(3, "Encapsulation: the car protects its own rules");
        try {
            out.println("  > corolla.accelerate(50) while engine is OFF ...");
            corolla.accelerate(50);
        } catch (CarException e) {
            out.println("  x Rejected: " + e.getMessage());
        }
        out.println("  > corolla.start()");
        corolla.start();
        out.println("  > accelerate(25) x 10  (Sedan max is " + corolla.maxSpeed() + " km/h)");
        dashboard.showOnly(EnumSet.noneOf(CarEventType.class));
        for (int i = 0; i < 10; i++) corolla.accelerate(25);
        dashboard.showAll();
        out.println("  = speed is " + corolla.speedKmh() + " km/h - clamped, never above max speed");
        corolla.brake(corolla.speedKmh());
        corolla.stop();

        // 4 ------------------------------------------------------------------
        section(4, "Polymorphism via Engine interface: start() sounds different");
        dashboard.showOnly(EnumSet.noneOf(CarEventType.class));
        for (Car car : garage.listCars()) {
            out.printf("  %-34s -> %s%n", car.label(), car.start());
            car.stop();
        }
        dashboard.showAll();

        // 5 ------------------------------------------------------------------
        section(5, "Strategy pattern: the same Supra in ECO / NORMAL / SPORT mode");
        dashboard.showOnly(EnumSet.noneOf(CarEventType.class));
        for (var mode : new mn.num.sad.car.domain.mode.DrivingMode[]{new EcoMode(), new NormalMode(), new SportMode()}) {
            supra.setDrivingMode(mode);
            supra.start();
            supra.accelerate(40);
            out.printf(Locale.US, "  %-6s one accelerate(40) -> %3d km/h | 100 km would need %.1f L%n",
                    mode.name(), supra.speedKmh(), supra.energyNeededFor(100));
            supra.brake(supra.speedKmh());
            supra.stop();
        }
        dashboard.showAll();

        // 6 ------------------------------------------------------------------
        section(6, "Interface Segregation: only some cars are Convertible / CargoCarrier");
        for (Car car : garage.listCars()) {
            String caps = (car instanceof Convertible ? "Convertible " : "")
                    + (car instanceof CargoCarrier ? "CargoCarrier" : "");
            out.printf("  %-34s extra capabilities: %s%n", car.label(), caps.isBlank() ? "-" : caps);
        }
        ((Convertible) supra).openRoof();
        out.println("  > supra.openRoof() -> roof open = " + ((Convertible) supra).isRoofOpen());
        CargoCarrier truck = (CargoCarrier) hilux;
        truck.load(600);
        try {
            out.println("  > hilux.load(700) ...");
            truck.load(700);
        } catch (CarException e) {
            out.println("  x Rejected: " + e.getMessage());
        }

        // 7 ------------------------------------------------------------------
        section(7, "Observer pattern: trips publish events to Dashboard + EventLog");
        dashboard.showOnly(EnumSet.of(CarEventType.ENGINE_STARTED, CarEventType.ENGINE_STOPPED,
                CarEventType.LOW_ENERGY, CarEventType.REFILLED, CarEventType.MODE_CHANGED));
        eventLog.clear();
        TripReport t1 = garage.takeTrip(ioniq.id(), 300, new NormalMode(), 100);
        out.println("  REPORT " + t1);
        TripReport t2 = garage.takeTrip(ioniq.id(), 200, new EcoMode(), 90);
        out.println("  REPORT " + t2);
        garage.refill(ioniq.id(), 100);
        TripReport t3 = garage.takeTrip(hilux.id(), 250, new NormalMode(), 90);
        out.println("  REPORT " + t3 + "  (600 kg cargo raises consumption)");
        TripReport t4 = garage.takeTrip(prado.id(), 150, new SportMode(), 140);
        out.println("  REPORT " + t4);
        out.printf("  EventLog recorded %d events (%d x DISTANCE_DRIVEN, %d x LOW_ENERGY)%n",
                eventLog.events().size(), eventLog.count(CarEventType.DISTANCE_DRIVEN),
                eventLog.count(CarEventType.LOW_ENERGY));
        dashboard.showAll();

        // 8 ------------------------------------------------------------------
        section(8, "Final state of the garage");
        for (Car car : garage.listCars()) {
            out.printf(Locale.US, "  %-34s odometer %6.1f km | %s%n", car.label(), car.odometerKm(), car.engine().storage());
        }
        out.printf(Locale.US, "  Fleet total: %.1f km%n", garage.totalFleetOdometerKm());
        banner("Demo finished");
    }

    private void banner(String text) {
        out.println();
        out.println("=".repeat(78));
        out.println("  " + text);
        out.println("=".repeat(78));
    }

    private void section(int n, String title) {
        out.println();
        out.println("--- " + n + ". " + title + " " + "-".repeat(Math.max(0, 70 - title.length())));
    }
}
