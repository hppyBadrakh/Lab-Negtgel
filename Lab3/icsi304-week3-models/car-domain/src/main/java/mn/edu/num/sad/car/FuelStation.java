package mn.edu.num.sad.car;

/**
 * Шатахуун түгээх станц. Car нь үүнийг зөвхөн refuel() аргын
 * параметр болгон түр ашиглана — талбар (field) болгон хадгалахгүй.
 * →  UML: Dependency (Car ..> FuelStation : uses)
 */
public class FuelStation {

    private final String name;
    private final FuelType fuelType;
    private final long pricePerLiterMnt;

    public FuelStation(String name, FuelType fuelType, long pricePerLiterMnt) {
        this.name = name;
        this.fuelType = fuelType;
        this.pricePerLiterMnt = pricePerLiterMnt;
    }

    /** Түлш цэнэглээд нийт үнийг (₮) буцаана. */
    public long fill(double liters) {
        if (liters <= 0) {
            throw new IllegalArgumentException("Liters must be positive");
        }
        return Math.round(liters * pricePerLiterMnt);
    }

    public String getName()         { return name; }
    public FuelType getFuelType()   { return fuelType; }
    public long getPricePerLiterMnt() { return pricePerLiterMnt; }
}
