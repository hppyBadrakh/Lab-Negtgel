package mn.num.sad.car.domain.event;

/** Immutable message sent from a car to its observers. */
public record CarEvent(CarEventType type, String carLabel, String message) {
}
