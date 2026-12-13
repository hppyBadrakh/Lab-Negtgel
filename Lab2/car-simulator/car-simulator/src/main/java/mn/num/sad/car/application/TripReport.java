package mn.num.sad.car.application;

import java.util.Locale;

/** Immutable result of a simulated trip. */
public record TripReport(String carLabel, String mode, int cruiseSpeedKmh, double plannedKm,
                         double drivenKm, double energyUsed, String unit, double energyLeftPercent) {

    public boolean completed() {
        return drivenKm + 1e-6 >= plannedKm;
    }

    @Override
    public String toString() {
        return String.format(Locale.US,
                "%s | %s @ %d km/h | %.1f / %.1f km %s | used %.2f %s | left %.0f%%",
                carLabel, mode, cruiseSpeedKmh, drivenKm, plannedKm,
                completed() ? "COMPLETED" : "STOPPED EARLY (out of energy)",
                energyUsed, unit, energyLeftPercent);
    }
}
