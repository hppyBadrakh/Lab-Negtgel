package mn.num.sad.car.infrastructure;

import mn.num.sad.car.domain.event.CarEvent;
import mn.num.sad.car.domain.event.CarEventListener;
import mn.num.sad.car.domain.event.CarEventType;

import java.util.ArrayList;
import java.util.List;

/** Second concrete OBSERVER: records every event (trip log / black box). */
public class EventLog implements CarEventListener {

    private final List<CarEvent> events = new ArrayList<>();

    @Override
    public void onEvent(CarEvent event) {
        events.add(event);
    }

    public List<CarEvent> events() {
        return List.copyOf(events);
    }

    public long count(CarEventType type) {
        return events.stream().filter(e -> e.type() == type).count();
    }

    public void clear() {
        events.clear();
    }
}
