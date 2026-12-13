package mn.num.sad.car.domain.vehicle;

/**
 * Optional capability (Interface Segregation). Only cars that really have a
 * folding roof implement it - a Sedan is never forced to throw
 * UnsupportedOperationException (which would also break Liskov).
 */
public interface Convertible {
    void openRoof();
    void closeRoof();
    boolean isRoofOpen();
}
