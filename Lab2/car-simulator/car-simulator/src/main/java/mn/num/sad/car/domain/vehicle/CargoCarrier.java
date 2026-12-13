package mn.num.sad.car.domain.vehicle;

/** Optional capability (Interface Segregation) for vehicles that carry cargo. */
public interface CargoCarrier {
    void load(double kg);
    void unload(double kg);
    double currentLoadKg();
    double payloadCapacityKg();
}
