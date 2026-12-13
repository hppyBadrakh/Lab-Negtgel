package mn.num.sad.car.presentation;

import mn.num.sad.car.application.GarageService;
import mn.num.sad.car.domain.event.CarEventType;
import mn.num.sad.car.domain.mode.DrivingMode;
import mn.num.sad.car.domain.mode.EcoMode;
import mn.num.sad.car.domain.mode.NormalMode;
import mn.num.sad.car.domain.mode.SportMode;
import mn.num.sad.car.domain.vehicle.Car;
import mn.num.sad.car.domain.vehicle.CarType;
import mn.num.sad.car.domain.vehicle.CargoCarrier;
import mn.num.sad.car.domain.vehicle.Convertible;
import mn.num.sad.car.infrastructure.ConsoleDashboard;

import java.io.PrintStream;
import java.util.EnumSet;
import java.util.List;
import java.util.Scanner;

/** PRESENTATION LAYER: interactive text menu. Contains no business rules. */
public class ConsoleMenu {

    private final GarageService garage;
    private final ConsoleDashboard dashboard;
    private final Scanner in;
    private final PrintStream out;

    public ConsoleMenu(GarageService garage, ConsoleDashboard dashboard, Scanner in, PrintStream out) {
        this.garage = garage;
        this.dashboard = dashboard;
        this.in = in;
        this.out = out;
    }

    public void run() {
        seed();
        out.println("Car Simulator - type a number and press Enter.");
        while (true) {
            out.println();
            out.println("1) List cars        2) Add car          3) Drive (manual)");
            out.println("4) Take a trip      5) Refuel/charge    6) Roof / cargo");
            out.println("0) Exit");
            String choice = ask("> ");
            if (choice == null || choice.equals("0")) {
                out.println("Bye!");
                return;
            }
            try {
                switch (choice) {
                    case "1" -> listCars();
                    case "2" -> addCar();
                    case "3" -> manualDrive();
                    case "4" -> trip();
                    case "5" -> refill();
                    case "6" -> extras();
                    default -> out.println("Unknown option.");
                }
            } catch (RuntimeException e) {
                out.println("  x " + e.getMessage());
            }
        }
    }

    private void seed() {
        garage.registerCar(CarType.SEDAN, "Toyota", "Corolla", 2022, "Silver");
        garage.registerCar(CarType.SPORTS, "Toyota", "GR Supra", 2024, "Red");
        garage.registerCar(CarType.SUV, "Toyota", "Land Cruiser Prado", 2021, "Black");
        garage.registerCar(CarType.ELECTRIC, "Hyundai", "Ioniq 5", 2023, "Blue");
        garage.registerCar(CarType.PICKUP, "Toyota", "Hilux", 2020, "White");
    }

    private void listCars() {
        garage.listCars().forEach(c -> out.println("  " + c.describe()));
    }

    private void addCar() {
        out.println("  Types: " + List.of(CarType.values()));
        CarType type = CarType.valueOf(ask("  type: ").trim().toUpperCase());
        String brand = ask("  brand: ");
        String model = ask("  model: ");
        int year = Integer.parseInt(ask("  year: ").trim());
        String color = ask("  color: ");
        Car car = garage.registerCar(type, brand, model, year, color);
        out.println("  Added " + car.describe());
    }

    private void manualDrive() {
        Car car = pickCar();
        out.println("  Commands: start | acc <kmh> | brake <kmh> | drive <km> | mode eco|normal|sport | stop | back");
        while (true) {
            String line = ask("  [" + car.id() + " " + car.speedKmh() + " km/h] $ ");
            if (line == null || line.equals("back")) return;
            String[] p = line.trim().split("\\s+");
            try {
                switch (p[0]) {
                    case "start" -> car.start();
                    case "stop" -> car.stop();
                    case "acc" -> car.accelerate(Integer.parseInt(p[1]));
                    case "brake" -> car.brake(Integer.parseInt(p[1]));
                    case "drive" -> car.drive(Double.parseDouble(p[1]));
                    case "mode" -> car.setDrivingMode(mode(p[1]));
                    default -> out.println("  ?");
                }
            } catch (RuntimeException e) {
                out.println("  x " + e.getMessage());
            }
        }
    }

    private void trip() {
        Car car = pickCar();
        double km = Double.parseDouble(ask("  distance km: ").trim());
        DrivingMode mode = mode(ask("  mode (eco/normal/sport): ").trim());
        int cruise = Integer.parseInt(ask("  cruise speed km/h: ").trim());
        dashboard.showOnly(EnumSet.complementOf(EnumSet.of(CarEventType.DISTANCE_DRIVEN, CarEventType.SPEED_CHANGED)));
        try {
            out.println("  REPORT " + garage.takeTrip(car.id(), km, mode, cruise));
        } finally {
            dashboard.showAll();
        }
    }

    private void refill() {
        Car car = pickCar();
        double amount = Double.parseDouble(ask("  amount (" + car.engine().storage().unit() + "): ").trim());
        garage.refill(car.id(), amount);
    }

    private void extras() {
        Car car = pickCar();
        if (car instanceof Convertible c) {
            if (c.isRoofOpen()) c.closeRoof(); else c.openRoof();
            out.println("  Roof is now " + (c.isRoofOpen() ? "open" : "closed"));
        } else if (car instanceof CargoCarrier cc) {
            double kg = Double.parseDouble(ask("  +kg to load (negative to unload): ").trim());
            if (kg >= 0) cc.load(kg); else cc.unload(-kg);
        } else {
            out.println("  This car has no roof or cargo features.");
        }
    }

    private Car pickCar() {
        listCars();
        return garage.getCar(ask("  car id (e.g. CAR-001): ").trim().toUpperCase());
    }

    private DrivingMode mode(String s) {
        return switch (s.toLowerCase()) {
            case "eco" -> new EcoMode();
            case "sport" -> new SportMode();
            default -> new NormalMode();
        };
    }

    private String ask(String prompt) {
        out.print(prompt);
        return in.hasNextLine() ? in.nextLine() : null;
    }
}
