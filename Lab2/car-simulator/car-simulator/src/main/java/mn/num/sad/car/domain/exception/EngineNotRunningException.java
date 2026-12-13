package mn.num.sad.car.domain.exception;

public class EngineNotRunningException extends CarException {
    public EngineNotRunningException(String carLabel) {
        super(carLabel + ": engine is not running - start it first.");
    }
}
