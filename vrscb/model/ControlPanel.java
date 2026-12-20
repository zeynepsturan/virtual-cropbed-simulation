package vrscb.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The control panel of the Gardener (FR-28 to FR-30, FR-42 to FR-44, Figures 3-11 and 3-14).
 * It is created with default values by the Backyard (FR-1) and holds
 * - the weather settings: sunny, cloudy and rainy percentages and the temperature offset,
 *   which the WeatherManager reads through the {@link WeatherSettings} interface;
 * - the five gardening tools and the tool the Gardener has selected.
 *
 * The GUI calls the methods of this class; every rejected request throws a
 * {@link GardenException} whose message can be shown as it is, and nothing changes (NFR-5).
 * The simulation controls (pause, resume, speed, advance, reset) are on
 * {@link Backyard#getClock()} and {@link Backyard#reset()}.
 */
public class ControlPanel implements WeatherSettings {

    /** Default weather settings of a new backyard (FR-1); the same values as mock-up M-4. */
    public static final int DEFAULT_SUNNY_PERCENT = 40;
    public static final int DEFAULT_CLOUDY_PERCENT = 35;
    public static final int DEFAULT_RAINY_PERCENT = 25;
    public static final double DEFAULT_TEMPERATURE_OFFSET = 0.0;

    private final Map<WeatherType, Double> percentages = new EnumMap<>(WeatherType.class);
    private double temperatureOffset = DEFAULT_TEMPERATURE_OFFSET;

    private final List<GardenTool> tools = new ArrayList<>();
    private GardenTool selectedTool;                 // null: no tool selected yet (FR-44)

    /** A control panel with the default weather settings, the five tools and no tool selected. */
    public ControlPanel() {
        percentages.put(WeatherType.SUNNY, (double) DEFAULT_SUNNY_PERCENT);
        percentages.put(WeatherType.CLOUDY, (double) DEFAULT_CLOUDY_PERCENT);
        percentages.put(WeatherType.RAINY, (double) DEFAULT_RAINY_PERCENT);
        tools.add(new WateringCan());
        tools.add(new FertilizerTool());
        tools.add(new SoilTiller());
        tools.add(new PestControlTool());
        tools.add(new HarvestingTool());
    }

    // ------------------------------------------------------------------
    // Weather settings (UC-12)
    // ------------------------------------------------------------------

    /**
     * FR-28 to FR-30: stores the weather settings, which the WeatherManager uses from the next
     * day on. The percentages are scaled proportionally to whole numbers that add up to 100;
     * if all three are 0 they become 33, 33 and 34 (FR-29).
     *
     * @throws GardenException if a percentage is not between 0 and 100 or the offset is outside
     *                         -15 °C to +15 °C (FR-30); nothing changes in that case
     */
    public void setWeather(double sunny, double cloudy, double rainy, double temperatureOffset) {
        Map<WeatherType, Double> values = new EnumMap<>(WeatherType.class);
        values.put(WeatherType.SUNNY, sunny);
        values.put(WeatherType.CLOUDY, cloudy);
        values.put(WeatherType.RAINY, rainy);
        setWeather(values, temperatureOffset);
    }

    /** Same as {@link #setWeather(double, double, double, double)} for any set of weather types. */
    public void setWeather(Map<WeatherType, Double> values, double temperatureOffset) {
        checkTemperatureOffset(temperatureOffset);
        for (WeatherType type : WeatherType.values()) {
            double value = values.getOrDefault(type, 0.0);
            if (!(value >= 0.0 && value <= 100.0)) {
                throw new GardenException("The " + type.getDisplayName().toLowerCase()
                        + " percentage must be between 0 and 100 (you entered " + number(value) + ").");
            }
        }
        percentages.putAll(normalize(values));
        this.temperatureOffset = temperatureOffset;
    }

    /**
     * FR-29: proportional scaling to whole percentages that add up to exactly 100 (largest
     * remainder method; a tie gives the extra point to the later type, so 0/0/0 -> 33/33/34).
     */
    static Map<WeatherType, Double> normalize(Map<WeatherType, Double> values) {
        WeatherType[] types = WeatherType.values();
        double total = 0.0;
        for (WeatherType type : types) {
            total += values.getOrDefault(type, 0.0);
        }
        double[] exact = new double[types.length];
        for (int i = 0; i < types.length; i++) {
            exact[i] = total > 0.0 ? values.getOrDefault(types[i], 0.0) * 100.0 / total : 100.0 / types.length;
        }

        int[] result = new int[types.length];
        int assigned = 0;
        for (int i = 0; i < types.length; i++) {
            result[i] = (int) Math.floor(exact[i] + 1e-9);
            assigned += result[i];
        }
        for (int point = assigned; point < 100; point++) {
            int best = -1;
            for (int i = 0; i < types.length; i++) {
                double remainder = exact[i] - result[i];
                if (best < 0 || remainder >= exact[best] - result[best]) {
                    best = i;
                }
            }
            result[best]++;
        }

        Map<WeatherType, Double> normalized = new EnumMap<>(WeatherType.class);
        for (int i = 0; i < types.length; i++) {
            normalized.put(types[i], (double) result[i]);
        }
        return normalized;
    }

    /** FR-30: the offset must be between -15 °C and +15 °C (Config). */
    private static void checkTemperatureOffset(double offset) {
        if (!(offset >= Config.TEMPERATURE_OFFSET_MIN && offset <= Config.TEMPERATURE_OFFSET_MAX)) {
            throw new GardenException(offsetMessage(Double.isNaN(offset) ? null : formatOffset(offset)));
        }
    }

    /**
     * Reads a temperature offset typed by the Gardener, for example "+5", "-3 °C" or "2.5"
     * (FR-30, NFR-4). Empty, non-numeric and out-of-range text is rejected with a message.
     */
    public static double parseTemperatureOffset(String text) {
        String cleaned = text == null ? "" : text.replace("°", "").replace("C", "").replace("c", "")
                .replace("+", "").trim();
        double value;
        try {
            value = Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            String entered = text == null ? "" : text.trim();
            throw new GardenException(offsetMessage(entered.isEmpty() ? null : "\"" + entered + "\""));
        }
        checkTemperatureOffset(value);
        return value;
    }

    private static String offsetMessage(String entered) {
        return "The temperature offset must be a number between " + formatOffset(Config.TEMPERATURE_OFFSET_MIN)
                + " and " + formatOffset(Config.TEMPERATURE_OFFSET_MAX)
                + (entered == null ? "." : " (you entered " + entered + ").");
    }

    private static String formatOffset(double offset) {
        return (offset > 0 ? "+" : "") + number(offset) + " °C";
    }

    /** 5.0 -> "5", 2.5 -> "2.5" */
    private static String number(double value) {
        return value == Math.rint(value) && !Double.isInfinite(value)
                ? String.valueOf((long) value) : String.valueOf(value);
    }

    @Override
    public double getPercentage(WeatherType type) {
        return percentages.getOrDefault(type, 0.0);
    }

    @Override
    public double getTemperatureOffset() {
        return temperatureOffset;
    }

    void restoreWeatherSettings(double sunny, double cloudy, double rainy, double offset) {
        setWeather(sunny, cloudy, rainy, offset);
    }

    void resetWeatherSettings() {
        setWeather(DEFAULT_SUNNY_PERCENT, DEFAULT_CLOUDY_PERCENT, DEFAULT_RAINY_PERCENT,
                DEFAULT_TEMPERATURE_OFFSET);
    }

    // ------------------------------------------------------------------
    // Gardening tools (UC-06 to UC-10)
    // ------------------------------------------------------------------

    /** The available tools in the order of the GUI. */
    public List<GardenTool> getTools() {
        return Collections.unmodifiableList(tools);
    }

    /** The tool of the given class, for example getTool(WateringCan.class), or null. */
    public <T extends GardenTool> T getTool(Class<T> type) {
        for (GardenTool tool : tools) {
            if (type.isInstance(tool)) {
                return type.cast(tool);
            }
        }
        return null;
    }

    /** NFR-11: adds a new kind of tool without changing this class. Returns false for null or duplicates. */
    public boolean addTool(GardenTool tool) {
        if (tool == null || tools.contains(tool)) {
            return false;
        }
        tools.add(tool);
        return true;
    }

    /** FR-43: selects one of the tools of this panel; null clears the selection. */
    public void selectTool(GardenTool tool) {
        if (tool != null && !tools.contains(tool)) {
            throw new IllegalArgumentException(tool.getName() + " is not a tool of this control panel");
        }
        selectedTool = tool;
    }

    /** The selected tool, or null if no tool is selected. */
    public GardenTool getSelectedTool() {
        return selectedTool;
    }

    /** FR-43: applies the selected tool to a whole bed. See {@link #applySelectedTool(RaisedBed, Plant)}. */
    public String applySelectedTool(RaisedBed bed) {
        return applySelectedTool(bed, null);
    }

    /**
     * FR-43, FR-44: applies the selected tool to the target the Gardener clicked.
     *
     * @param bed   the clicked bed, or the bed of the clicked plant (see Backyard.findBedOf)
     * @param plant the clicked plant, or null if the Gardener clicked the bed itself
     * @return a message for the Gardener that describes what happened (for the status bar)
     * @throws GardenException if no tool is selected (FR-44) or the tool cannot be applied;
     *                         a PlantException of the plant is passed on as a GardenException
     *                         with the same message, so the GUI only has to catch one type
     */
    public String applySelectedTool(RaisedBed bed, Plant plant) {
        if (selectedTool == null) {
            List<String> names = new ArrayList<>();
            for (GardenTool tool : tools) {
                names.add(tool.getName());
            }
            throw new GardenException("Select a tool first (" + String.join(", ", names)
                    + "), then click the bed or plant again.");
        }
        if (bed == null) {
            throw new IllegalArgumentException("bed must not be null");
        }
        if (bed.isRemoved()) {
            throw new GardenException(bed.getName() + " has been removed from the backyard. Choose another bed.");
        }
        if (plant != null && !bed.contains(plant)) {
            throw new IllegalArgumentException(plant.getName() + " is not in " + bed.getName());
        }
        try {
            return selectedTool.use(bed, plant);
        } catch (PlantException e) {
            throw new GardenException(e.getMessage(), e);
        }
    }
}
