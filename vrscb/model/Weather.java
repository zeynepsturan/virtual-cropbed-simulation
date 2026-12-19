package vrscb.model;

import java.util.Locale;
import java.util.Objects;

/**
 * The weather of one simulated day (FR-31, FR-32): the sky condition, the temperature in °C
 * and the TemperatureState derived from that temperature.
 *
 * A Weather object is immutable. The WeatherManager creates a new one at the start of every
 * day and sends it to all WeatherObservers (FR-33):
 * - Plants read {@link #getTemperatureState()} for heat wave / cold snap damage (FR-34).
 * - SoilModules read {@link #getSoilMoistureChange()} for the daily moisture change (FR-17).
 */
public final class Weather {

    private final WeatherType type;
    private final double temperature;
    private final TemperatureState temperatureState;

    /**
     * @param type        the sky condition of the day
     * @param temperature the final temperature of the day in °C (base temperature + offset)
     */
    public Weather(WeatherType type, double temperature) {
        if (type == null) {
            throw new IllegalArgumentException("Weather type must not be null");
        }
        if (Double.isNaN(temperature) || Double.isInfinite(temperature)) {
            throw new IllegalArgumentException("Temperature must be a finite number: " + temperature);
        }
        this.type = type;
        this.temperature = temperature;
        this.temperatureState = temperatureStateFor(temperature);
    }

    /**
     * FR-32: EXTREME_HEAT at or above 40 °C, HEAT_WAVE at or above 35 °C, FROST at or below
     * 0 °C, COLD_SNAP at or below 5 °C, NORMAL otherwise (thresholds in Table 3-3).
     */
    public static TemperatureState temperatureStateFor(double temperature) {
        if (temperature >= Config.EXTREME_HEAT_THRESHOLD) {
            return TemperatureState.EXTREME_HEAT;
        }
        if (temperature <= Config.FROST_THRESHOLD) {
            return TemperatureState.FROST;
        }
        if (temperature >= Config.HEAT_WAVE_THRESHOLD) {
            return TemperatureState.HEAT_WAVE;
        }
        if (temperature <= Config.COLD_SNAP_THRESHOLD) {
            return TemperatureState.COLD_SNAP;
        }
        return TemperatureState.NORMAL;
    }

    public WeatherType getType() {
        return type;
    }

    /** Temperature of the day in °C. */
    public double getTemperature() {
        return temperature;
    }

    public TemperatureState getTemperatureState() {
        return temperatureState;
    }

    /**
     * Daily change of soil moisture caused by this weather (FR-17, Table 3-3): the change of the
     * sky condition plus the additional loss during a HEAT_WAVE or EXTREME_HEAT. Can be negative.
     */
    public double getSoilMoistureChange() {
        double change = type.getSoilMoistureChange();
        if (temperatureState == TemperatureState.HEAT_WAVE) {
            change += Config.SOIL_MOISTURE_HEAT_WAVE_EXTRA;
        } else if (temperatureState == TemperatureState.EXTREME_HEAT) {
            change += Config.SOIL_MOISTURE_EXTREME_HEAT_EXTRA;
        }
        return change;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Weather)) {
            return false;
        }
        Weather that = (Weather) other;
        return type == that.type && Double.compare(temperature, that.temperature) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, temperature);
    }

    /** For example "SUNNY 27.3°C NORMAL". */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s %.1f°C %s", type, temperature, temperatureState);
    }
}
