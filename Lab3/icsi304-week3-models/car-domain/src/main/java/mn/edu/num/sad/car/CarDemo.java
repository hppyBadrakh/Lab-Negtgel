package mn.edu.num.sad.car;

/** Ангид үзүүлэх жишээ: класс хоорондын харилцааг ажиллуулж харуулна. */
public class CarDemo {

    public static void main(String[] args) {
        Car prius = new Car("JTDKN3DU0A0123456", "Toyota Prius", 2015,
                "2ZR-FXE-778812", 98, FuelType.HYBRID, 15);

        Driver bat = new Driver("УБ-1234567", "Бат");
        Garage garage = new Garage("МУИС-ийн зогсоол", 2);
        FuelStation station = new FuelStation("Петровис #12", FuelType.HYBRID, 2_550);

        garage.park(prius);                        // aggregation
        bat.drive(prius);                          // association
        prius.drive(42);
        long cost = prius.refuel(station, 30);     // dependency
        prius.stop();
        garage.release(prius);

        System.out.printf("%s (%d он), жолооч: %s%n", prius.getBrand(), prius.getYear(), prius.getDriver().getName());
        System.out.printf("Хөдөлгүүр: %s, %d hp%n", prius.getEngine().getEngineNumber(), prius.getEngine().getHorsepower());
        System.out.printf("Дугуй: %d ширхэг, гүйлт: %d км%n", prius.getWheels().size(), prius.getMileageKm());
        System.out.printf("Түлш: %.1f л, төлсөн: %,d ₮%n", prius.getFuelLevelLiters(), cost);
    }
}
