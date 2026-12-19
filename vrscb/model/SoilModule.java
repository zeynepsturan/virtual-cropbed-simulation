package vrscb.model;

import java.util.Locale;
import java.util.function.IntSupplier;

/**
 * The soil of one raised bed: its moisture and its quality, both between 0 and 1
 * (FR-3, FR-17 to FR-22, FR-41, FR-46). Every raised bed owns exactly one SoilModule
 * (composition, design decision of Section 3.2.1).
 *
 * The SoilModule is both a weather observer and a time observer (Figure 3-15):
 * - {@link #weatherChanged(Weather)} only stores the weather of the new day,
 * - {@link #dayPassed(int)} changes the moisture according to that weather (FR-17) and lowers
 *   the quality by what the living plants of the bed have used.
 *
 * IMPORTANT for the SimulationClock: plants read the soil moisture in their own dayPassed, so a
 * SoilModule must receive dayPassed BEFORE the plants of its bed. The RaisedBed registers its
 * SoilModule when the bed is created, i.e. before any of its plants, and the clock notifies
 * observers in registration order.
 *
 * Moisture and quality are private and change only through the operations of this class.
 * Whether an operation is allowed (for example tilling only an empty bed, FR-21) is decided
 * by the RaisedBed and the gardening tools, which know the plants of the bed.
 */
public class SoilModule implements SoilReader, TimeObserver, WeatherObserver {

    private double moisture = Config.INITIAL_SOIL_MOISTURE;
    private double quality = Config.INITIAL_SOIL_QUALITY;
    private Weather todaysWeather;           // null until the first weather notification
    /** Number of living plants in the bed; they use the nutrients of the soil every day. */
    private final IntSupplier livingPlants;

    /** A soil without plants (used by tests and by beds that are being built). */
    public SoilModule() {
        this(() -> 0);
    }

    /** A soil whose bed reports how many living plants use it. */
    public SoilModule(IntSupplier livingPlants) {
        if (livingPlants == null) {
            throw new IllegalArgumentException("livingPlants must not be null");
        }
        this.livingPlants = livingPlants;
    }

    // ------------------------------------------------------------------
    // Time and weather
    // ------------------------------------------------------------------

    /** Stores the weather of the new day; the moisture changes once a day in dayPassed. */
    @Override
    public void weatherChanged(Weather weather) {
        this.todaysWeather = weather;
    }

    /**
     * FR-17: the moisture changes according to the day's weather (Table 3-3):
     * SUNNY -0.08, CLOUDY -0.04, RAINY +0.20, and an additional -0.05 during a HEAT_WAVE.
     * If no weather has been received yet, the moisture does not change.
     * Every living plant of the bed also uses some of the soil quality each day (Table 3-3), so
     * the Gardener has to fertilize or, between two crops, till the soil.
     */
    @Override
    public void dayPassed(int day) {
        quality = clamp(quality - livingPlants.getAsInt() * Config.PLANT_DAILY_SOIL_USE);
        if (todaysWeather == null) {
            return;
        }
        moisture = clamp(moisture + todaysWeather.getSoilMoistureChange());
        // A raised bed drains well: very wet soil loses water, but not below the drainage limit.
        // So long rain does not drown the plants; only too much watering by the Gardener does.
        if (moisture > Config.SOIL_DRAINAGE_LIMIT) {
            moisture = Math.max(Config.SOIL_DRAINAGE_LIMIT, moisture - Config.SOIL_DRAINAGE_PER_DAY);
        }
    }

    // ------------------------------------------------------------------
    // Actions of the Gardener's tools
    // ------------------------------------------------------------------

    /** WateringCan (FR-18): moisture + 0.30. No increase above 1 (UC-06). */
    public void water() {
        moisture = clamp(moisture + Config.WATERING_SOIL_MOISTURE);
    }

    /** FertilizerTool (FR-19): quality + 0.10. No increase above 1 (UC-07). */
    public void fertilize() {
        quality = clamp(quality + Config.FERTILIZER_SOIL_QUALITY);
    }

    /**
     * SoilTiller (FR-20): quality + 0.25. The SoilTiller must check BEFORE calling this
     * that the bed contains no plants (FR-21).
     */
    public void till() {
        quality = clamp(quality + Config.TILLER_SOIL_QUALITY);
    }

    /** Called by the HarvestingTool after every harvest (FR-46): quality - 0.05. */
    public void depleteAfterHarvest() {
        quality = clamp(quality - Config.HARVEST_SOIL_DEPLETION);
    }

    /** Reset of the simulation (FR-41): back to the initial soil values of Table 3-3. */
    public void reset() {
        moisture = Config.INITIAL_SOIL_MOISTURE;
        quality = Config.INITIAL_SOIL_QUALITY;
        todaysWeather = null;
    }

    void restoreState(double moisture, double quality, Weather todaysWeather) {
        if (!Double.isFinite(moisture) || moisture < 0 || moisture > 1
                || !Double.isFinite(quality) || quality < 0 || quality > 1) {
            throw new IllegalArgumentException("Invalid saved soil state.");
        }
        this.moisture = moisture;
        this.quality = quality;
        this.todaysWeather = todaysWeather;
    }

    // ------------------------------------------------------------------
    // Getters (SoilReader for the plants; the GUI only reads)
    // ------------------------------------------------------------------

    @Override
    public double getMoisture() {
        return moisture;
    }

    @Override
    public double getQuality() {
        return quality;
    }

    // ------------------------------------------------------------------

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "SoilModule [moisture %.2f, quality %.2f]", moisture, quality);
    }
}
