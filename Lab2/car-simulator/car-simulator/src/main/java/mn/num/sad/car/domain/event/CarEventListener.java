package mn.num.sad.car.domain.event;

/**
 * OBSERVER pattern. A car announces what happens to it; dashboards, loggers
 * or alarms subscribe. The car does not know who is listening (low coupling).
 */
@FunctionalInterface
public interface CarEventListener {
    void onEvent(CarEvent event);
}
