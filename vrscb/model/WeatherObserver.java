package vrscb.model;

/** Notified by the WeatherManager when the weather of a new day is set (FR-33). */
public interface WeatherObserver {
    void weatherChanged(Weather weather);
}
