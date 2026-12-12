package vrscb.model;

/**
 * What the WeatherManager needs to know to generate the weather of a day (FR-28, FR-31, FR-32).
 * The ControlPanel implements this interface, so the WeatherManager depends only on this
 * interface and not on the ControlPanel itself.
 *
 * The ControlPanel is responsible for normalizing the percentages (FR-29) and for rejecting an
 * offset outside -10 °C to +10 °C (FR-30). The WeatherManager uses the values as they are.
 */
public interface WeatherSettings {

    /**
     * Share of days with the given weather type, in percent (normally 0..100, all types together 100).
     * The WeatherManager uses the values as weights, so they do not have to add up to exactly 100.
     */
    double getPercentage(WeatherType type);

    /** Temperature offset in °C that is added to every generated temperature (FR-32). */
    double getTemperatureOffset();
}
