package mn.num.sad.car.domain.exception;

public class CargoOverloadException extends CarException {
    public CargoOverloadException(double requestedKg, double freeKg) {
        super(String.format(java.util.Locale.US,
                "Cannot load %.0f kg - only %.0f kg of payload left.", requestedKg, freeKg));
    }
}
