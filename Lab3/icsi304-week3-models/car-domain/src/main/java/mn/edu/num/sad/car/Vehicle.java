package mn.edu.num.sad.car;

import java.time.Year;
import java.util.Objects;

/**
 * Бүх тээврийн хэрэгслийн хийсвэр эцэг класс.
 * Car нь үүнээс удамшина  →  UML: Inheritance (<|--)
 */
public abstract class Vehicle {

    private final String vin;
    private final String brand;
    private final int year;

    protected Vehicle(String vin, String brand, int year) {
        this.vin = Objects.requireNonNull(vin, "vin");
        this.brand = Objects.requireNonNull(brand, "brand");
        this.year = year;
    }

    public int getAge() {
        return Year.now().getValue() - year;
    }

    public String getVin()   { return vin; }
    public String getBrand() { return brand; }
    public int getYear()     { return year; }
}
