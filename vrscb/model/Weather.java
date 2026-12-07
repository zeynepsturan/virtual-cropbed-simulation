package vrscb.model;

/**
 * PLACEHOLDER written by Person A only so that this package compiles.
 * Person B owns the real Weather class and replaces this file.
 * Person A only needs one thing from it: getTemperatureState().
 */
public class Weather {
    private final TemperatureState temperatureState;

    public Weather(TemperatureState temperatureState) {
        this.temperatureState = temperatureState;
    }

    public TemperatureState getTemperatureState() {
        return temperatureState;
    }
}
