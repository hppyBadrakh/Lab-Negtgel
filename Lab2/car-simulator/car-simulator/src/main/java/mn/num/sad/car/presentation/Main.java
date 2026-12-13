package mn.num.sad.car.presentation;

import mn.num.sad.car.application.GarageService;
import mn.num.sad.car.application.TripSimulator;
import mn.num.sad.car.domain.event.CarEventListener;
import mn.num.sad.car.infrastructure.ConsoleDashboard;
import mn.num.sad.car.infrastructure.EventLog;
import mn.num.sad.car.infrastructure.InMemoryCarRepository;

import java.util.List;
import java.util.Scanner;

/**
 * COMPOSITION ROOT: the only place where concrete classes of all layers are
 * wired together (manual dependency injection).
 *
 * Run:  java -jar target/car-simulator-1.0.0.jar          (interactive menu)
 *       java -jar target/car-simulator-1.0.0.jar --demo   (scripted demo for the presentation)
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ConsoleDashboard dashboard = new ConsoleDashboard(System.out);
        EventLog eventLog = new EventLog();
        List<CarEventListener> listeners = List.of(dashboard, eventLog);

        GarageService garage = new GarageService(new InMemoryCarRepository(), new TripSimulator(), listeners);

        boolean demo = args.length > 0 && args[0].equalsIgnoreCase("--demo");
        if (demo) {
            new DemoScenario(garage, dashboard, eventLog, System.out).run();
        } else {
            new ConsoleMenu(garage, dashboard, new Scanner(System.in), System.out).run();
        }
    }
}
