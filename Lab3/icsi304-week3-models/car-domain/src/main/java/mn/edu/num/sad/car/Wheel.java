package mn.edu.num.sad.car;

/**
 * Дугуй. Car-ийн бүрэлдэхүүн хэсэг — Car-гүйгээр энэ моделд утгагүй.
 * →  UML: Composition (Car "1" *-- "4" Wheel)
 */
public class Wheel {

    private static final double RECOMMENDED_PRESSURE_BAR = 2.3;

    private final WheelPosition position;
    private final int sizeInch;
    private double pressureBar;

    public Wheel(WheelPosition position, int sizeInch) {
        this.position = position;
        this.sizeInch = sizeInch;
        this.pressureBar = RECOMMENDED_PRESSURE_BAR;
    }

    public void inflate(double targetBar) {
        if (targetBar <= 0) {
            throw new IllegalArgumentException("Pressure must be positive");
        }
        this.pressureBar = targetBar;
    }

    public WheelPosition getPosition() { return position; }
    public int getSizeInch()           { return sizeInch; }
    public double getPressureBar()     { return pressureBar; }
}
