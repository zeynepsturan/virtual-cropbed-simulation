package vrscb.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates the weather of every simulated day and notifies the weather observers
 * (FR-31 to FR-33). Subject of the Observer pattern (NFR-15).
 *
 * The WeatherManager only knows the {@link WeatherObserver} and {@link WeatherSettings}
 * interfaces, never Plant, SoilModule or ControlPanel, so a new object can subscribe to
 * weather changes without changing this class (SC-6).
 *
 * The SimulationClock calls {@link #generateWeather()} once at the start of every day,
 * BEFORE it notifies its time observers (FR-40).
 */
public class WeatherManager {

    private final WeatherSettings settings;
    private final Random random;
    private final List<WeatherObserver> observers = new ArrayList<>();
    private Weather currentWeather;

    /**
     * Creates the manager and generates the weather of day 0, so that the StatusView has a
     * weather to show from the start (FR-50). Nobody is registered yet, so nobody is notified.
     *
     * @param settings the weather percentages and the temperature offset (the ControlPanel)
     * @param random   the shared Random of the simulation; a seeded Random makes a run
     *                 reproducible (NFR-13)
     */
    public WeatherManager(WeatherSettings settings, Random random) {
        if (settings == null || random == null) {
            throw new IllegalArgumentException("settings and random must not be null");
        }
        this.settings = settings;
        this.random = random;
        this.currentWeather = createWeather();
    }

    // ------------------------------------------------------------------
    // Observer registration
    // ------------------------------------------------------------------

    /**
     * Registers an observer. Observers are notified in the order they were registered.
     * Returns false (and changes nothing) if the observer is null or already registered.
     */
    public boolean register(WeatherObserver observer) {
        if (observer == null || observers.contains(observer)) {
            return false;
        }
        observers.add(observer);
        return true;
    }

    /** Removes an observer (for example a removed plant or bed). Returns false if it was not registered. */
    public boolean unregister(WeatherObserver observer) {
        return observers.remove(observer);
    }

    public int getObserverCount() {
        return observers.size();
    }

    // ------------------------------------------------------------------
    // Daily weather
    // ------------------------------------------------------------------

    /**
     * Generates the weather of a new day and notifies every registered observer (FR-31 to FR-33):
     * 1. choose SUNNY, CLOUDY or RAINY with the percentages of the settings (FR-31),
     * 2. temperature = random value in the range of that type + temperature offset (FR-32),
     * 3. the TemperatureState is derived from the temperature by {@link Weather} (FR-32),
     * 4. every WeatherObserver receives the new weather (FR-33).
     *
     * @return the weather of the new day
     */
    public Weather generateWeather() {
        currentWeather = createWeather();
        notifyObservers();
        return currentWeather;
    }

    /** The weather of the current day (never null). */
    public Weather getCurrentWeather() {
        return currentWeather;
    }

    void restoreCurrentWeather(Weather weather) {
        if (weather == null) throw new IllegalArgumentException("weather must not be null");
        currentWeather = weather;
        notifyObservers();
    }

    private Weather createWeather() {
        WeatherType type = chooseType();
        double temperature = type.randomBaseTemperature(random) + settings.getTemperatureOffset();
        return new Weather(type, temperature);
    }

    /**
     * Picks a weather type at random, weighted by its percentage. A type with 0 % is never
     * chosen. If all percentages are 0, every type has the same chance (FR-29).
     */
    private WeatherType chooseType() {
        WeatherType[] types = WeatherType.values();
        double total = 0.0;
        for (WeatherType type : types) {
            total += weightOf(type);
        }
        if (total <= 0.0) {
            return types[random.nextInt(types.length)];
        }

        double r = random.nextDouble() * total;
        WeatherType lastPossible = null;
        for (WeatherType type : types) {
            double weight = weightOf(type);
            if (weight <= 0.0) {
                continue;
            }
            lastPossible = type;
            r -= weight;
            if (r < 0.0) {
                return type;
            }
        }
        return lastPossible;          // only reached through floating-point rounding
    }

    /** Percentage of a type as a weight; negative or invalid values count as 0. */
    private double weightOf(WeatherType type) {
        double value = settings.getPercentage(type);
        return (Double.isFinite(value) && value > 0.0) ? value : 0.0;
    }

    /** Notifies a copy of the list, so an observer may unregister itself while being notified. */
    private void notifyObservers() {
        for (WeatherObserver observer : new ArrayList<>(observers)) {
            observer.weatherChanged(currentWeather);
        }
    }
}
