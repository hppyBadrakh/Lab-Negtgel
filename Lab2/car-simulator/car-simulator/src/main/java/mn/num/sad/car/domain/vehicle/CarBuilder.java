package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.engine.Engine;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * BUILDER pattern - step-by-step, readable construction of a Car with
 * sensible defaults. It is the ONLY public way to create cars (the subclass
 * constructors are package-private), which is encapsulation at package level.
 *
 * <pre>
 * Car car = new CarBuilder(CarType.SPORTS)
 *         .brand("Toyota").model("GR86").year(2024).color("Red")
 *         .build();
 * </pre>
 */
public class CarBuilder {

    private static final AtomicInteger SEQUENCE = new AtomicInteger(1);

    private final CarType type;
    private String brand;
    private String model;
    private int year = 2024;
    private String color = "White";
    private Engine engine;

    public CarBuilder(CarType type) {
        this.type = Objects.requireNonNull(type, "type");
    }

    public CarBuilder brand(String brand) { this.brand = brand; return this; }
    public CarBuilder model(String model) { this.model = model; return this; }
    public CarBuilder year(int year) { this.year = year; return this; }
    public CarBuilder color(String color) { this.color = color; return this; }
    public CarBuilder engine(Engine engine) { this.engine = engine; return this; }

    public Car build() {
        if (brand == null || brand.isBlank()) throw new IllegalStateException("brand is required");
        if (model == null || model.isBlank()) throw new IllegalStateException("model is required");
        Engine chosen = (engine != null) ? engine : type.defaultEngine();
        String id = String.format("CAR-%03d", SEQUENCE.getAndIncrement());
        return type.create(new CarSpec(id, brand, model, year, color, chosen));
    }
}
