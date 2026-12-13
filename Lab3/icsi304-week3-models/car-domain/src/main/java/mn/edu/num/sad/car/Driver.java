package mn.edu.num.sad.car;

/**
 * Жолооч. Car-ийг жолооддог боловч Car-ийн хэсэг биш, бие даан оршино.
 * →  UML: Association (Car "0..*" --> "0..1" Driver : driven by)
 */
public class Driver {

    private final String licenseNumber;
    private final String name;

    public Driver(String licenseNumber, String name) {
        this.licenseNumber = licenseNumber;
        this.name = name;
    }

    /** Жолооч машинд сууж, хөдөлгүүрийг асаана. */
    public void drive(Car car) {
        car.assignDriver(this);
        car.start();
    }

    public String getLicenseNumber() { return licenseNumber; }
    public String getName()          { return name; }
}
