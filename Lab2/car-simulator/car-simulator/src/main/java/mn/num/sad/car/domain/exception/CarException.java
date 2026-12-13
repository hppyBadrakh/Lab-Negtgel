package mn.num.sad.car.domain.exception;

/** Base type for all domain errors, so callers can catch one type. */
public class CarException extends RuntimeException {
    public CarException(String message) {
        super(message);
    }
}
