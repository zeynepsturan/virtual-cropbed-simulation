package vrscb.model;

import java.util.Random;

/**
 * The sky condition of a day (FR-31): SUNNY, CLOUDY or RAINY.
 *
 * Each type carries its own numbers from Table 3-3 (base temperature range and daily soil
 * moisture change), so neither the WeatherManager nor the SoilModule needs a switch on the
 * weather type. A new weather condition is added by adding one constant here.
 */
public enum WeatherType {
    SUNNY("Sunny", Config.TEMPERATURE_RANGE_SUNNY, Config.SOIL_MOISTURE_SUNNY),
    CLOUDY("Cloudy", Config.TEMPERATURE_RANGE_CLOUDY, Config.SOIL_MOISTURE_CLOUDY),
    RAINY("Rainy", Config.TEMPERATURE_RANGE_RAINY, Config.SOIL_MOISTURE_RAINY);

    private final String displayName;
    private final double minTemperature;
    private final double maxTemperature;
    private final double soilMoistureChange;

    WeatherType(String displayName, double[] temperatureRange, double soilMoistureChange) {
        this.displayName = displayName;
        this.minTemperature = temperatureRange[0];
        this.maxTemperature = temperatureRange[1];
        this.soilMoistureChange = soilMoistureChange;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Lower bound of the base temperature range in °C, before the offset (Table 3-3). */
    public double getMinTemperature() {
        return minTemperature;
    }

    /** Upper bound of the base temperature range in °C, before the offset (Table 3-3). */
    public double getMaxTemperature() {
        return maxTemperature;
    }

    /** Daily soil moisture change of this sky condition, without the heat wave extra (FR-17). */
    public double getSoilMoistureChange() {
        return soilMoistureChange;
    }

    /**
     * A random base temperature in the range of this type (FR-32). The WeatherManager adds the
     * temperature offset of the ControlPanel to it. Uses the shared Random of the simulation so
     * that a run can be reproduced with a seed (NFR-13).
     */
    public double randomBaseTemperature(Random random) {
        return minTemperature + random.nextDouble() * (maxTemperature - minTemperature);
    }
}
