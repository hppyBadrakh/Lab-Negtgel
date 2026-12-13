package mn.num.sad.car.domain.vehicle;

import mn.num.sad.car.domain.engine.Engine;

/** Immutable data needed to construct any Car. Produced by {@link CarBuilder}. */
public record CarSpec(String id, String brand, String model, int year, String color, Engine engine) {
}
