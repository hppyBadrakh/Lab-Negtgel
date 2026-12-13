package mn.num.sad.car.infrastructure;

import mn.num.sad.car.domain.event.CarEvent;
import mn.num.sad.car.domain.event.CarEventListener;
import mn.num.sad.car.domain.event.CarEventType;

import java.io.PrintStream;
import java.util.EnumSet;
import java.util.Set;

/** Concrete OBSERVER: prints car events like a dashboard display. */
public class ConsoleDashboard implements CarEventListener {

    private final PrintStream out;
    private Set<CarEventType> visible = EnumSet.allOf(CarEventType.class);

    public ConsoleDashboard(PrintStream out) {
        this.out = out;
    }

    /** Hide noisy events (e.g. during long trips). */
    public void showOnly(Set<CarEventType> types) {
        this.visible = types.isEmpty() ? EnumSet.noneOf(CarEventType.class) : EnumSet.copyOf(types);
    }

    public void showAll() {
        this.visible = EnumSet.allOf(CarEventType.class);
    }

    @Override
    public void onEvent(CarEvent e) {
        if (!visible.contains(e.type())) return;
        String icon = switch (e.type()) {
            case LOW_ENERGY -> "!! ";
            case ENGINE_STARTED, ENGINE_STOPPED -> "*  ";
            case REFILLED -> "+  ";
            default -> "   ";
        };
        out.println("    " + icon + "[dashboard " + e.carLabel() + "] " + e.message());
    }
}
