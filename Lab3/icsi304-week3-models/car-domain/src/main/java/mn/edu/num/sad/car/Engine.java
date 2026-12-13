package mn.edu.num.sad.car;

/**
 * Хөдөлгүүр. Car дотор үүсгэгдэж, Car-тай хамт устдаг.
 * →  UML: Composition (Car *-- Engine)
 */
public class Engine {

    private final String engineNumber;
    private final int horsepower;
    private final FuelType fuelType;
    private boolean running;

    public Engine(String engineNumber, int horsepower, FuelType fuelType) {
        this.engineNumber = engineNumber;
        this.horsepower = horsepower;
        this.fuelType = fuelType;
    }

    public void start() { running = true; }
    public void stop()  { running = false; }

    public boolean isRunning()     { return running; }
    public String getEngineNumber() { return engineNumber; }
    public int getHorsepower()     { return horsepower; }
    public FuelType getFuelType()  { return fuelType; }
}
