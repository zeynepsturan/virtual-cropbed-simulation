package vrscb.model;

import java.util.EnumMap;
import java.util.Map;

/**
 * All parameters of Tables 3-1, 3-2 and 3-3 of the RAD in ONE place (NFR-12).
 * Change a number here and the whole simulation uses it.
 */
public final class Config {

    private Config() { }

    // ------------------------------------------------------------------
    // Table 3-1: plant species
    // ------------------------------------------------------------------

    /**
     * Stage boundaries (last day of each stage) and expected yield of one species.
     * floweringEnd is -1 for species without a FLOWERING stage.
     */
    public record SpeciesData(Category category, int seedEnd, int seedlingEnd, int vegetativeEnd,
                              int floweringEnd, int matureFrom, double expectedYieldKg) {
        public boolean hasFlowering() {
            return floweringEnd >= 0;
        }
    }

    private static final Map<Species, SpeciesData> SPECIES = new EnumMap<>(Species.class);

    static {
        SPECIES.put(Species.TOMATO, new SpeciesData(Category.FRUITING, 5, 17, 42, 69, 70, 1.8));
        SPECIES.put(Species.PEPPER, new SpeciesData(Category.FRUITING, 5, 16, 39, 64, 65, 1.8));
        SPECIES.put(Species.CUCUMBER, new SpeciesData(Category.FRUITING, 5, 15, 36, 59, 60, 1.0));
        SPECIES.put(Species.LETTUCE, new SpeciesData(Category.LEAFY, 5, 10, 39, -1, 40, 0.3));
        SPECIES.put(Species.SPINACH, new SpeciesData(Category.LEAFY, 5, 10, 39, -1, 40, 0.15));
        SPECIES.put(Species.ARUGULA, new SpeciesData(Category.LEAFY, 2, 8, 29, -1, 30, 0.1));
        SPECIES.put(Species.CARROT, new SpeciesData(Category.ROOT, 5, 18, 69, -1, 70, 0.06));
        SPECIES.put(Species.RADISH, new SpeciesData(Category.ROOT, 2, 6, 24, -1, 25, 0.05));
        SPECIES.put(Species.BEET, new SpeciesData(Category.ROOT, 5, 14, 54, -1, 55, 0.14));
        SPECIES.put(Species.BEAN, new SpeciesData(Category.LEGUME, 5, 12, 30, 49, 50, 0.11));
        SPECIES.put(Species.PEA, new SpeciesData(Category.LEGUME, 5, 15, 36, 59, 60, 0.09));
        SPECIES.put(Species.BASIL, new SpeciesData(Category.HERB, 5, 15, 59, -1, 60, 0.2));
        SPECIES.put(Species.MINT, new SpeciesData(Category.HERB, 5, 18, 69, -1, 70, 0.2));
        SPECIES.put(Species.PARSLEY, new SpeciesData(Category.HERB, 5, 18, 69, -1, 70, 0.1));
        SPECIES.put(Species.BROCCOLI, new SpeciesData(Category.BRASSICA, 5, 15, 36, 59, 60, 0.54));
        SPECIES.put(Species.CAULIFLOWER, new SpeciesData(Category.BRASSICA, 5, 14, 33, 54, 55, 0.79));
        SPECIES.put(Species.CABBAGE, new SpeciesData(Category.BRASSICA, 5, 16, 64, -1, 65, 0.9));
    }

    public static SpeciesData species(Species species) {
        return SPECIES.get(species);
    }

    // ------------------------------------------------------------------
    // Table 3-2: plant categories
    // ------------------------------------------------------------------

    /**
     * Category parameters. stageAfterHarvest is null and regrowthDays is 0
     * for single-harvest categories (the plant is removed).
     */
    public record CategoryData(boolean repeatHarvest, int harvestsPerPlant, GrowthStage stageAfterHarvest,
                               int regrowthDays, double soilQualityNeed) { }

    private static final Map<Category, CategoryData> CATEGORIES = new EnumMap<>(Category.class);

    static {
        CATEGORIES.put(Category.FRUITING, new CategoryData(true, 4, GrowthStage.FLOWERING, 7, 0.70));
        CATEGORIES.put(Category.LEGUME, new CategoryData(true, 3, GrowthStage.FLOWERING, 5, 0.40));
        CATEGORIES.put(Category.LEAFY, new CategoryData(true, 3, GrowthStage.VEGETATIVE, 10, 0.50));
        CATEGORIES.put(Category.HERB, new CategoryData(true, 4, GrowthStage.VEGETATIVE, 10, 0.50));
        CATEGORIES.put(Category.ROOT, new CategoryData(false, 1, null, 0, 0.60));
        CATEGORIES.put(Category.BRASSICA, new CategoryData(false, 1, null, 0, 0.70));
    }

    public static CategoryData category(Category category) {
        return CATEGORIES.get(category);
    }

    // ------------------------------------------------------------------
    // Table 3-3: simulation parameters
    // ------------------------------------------------------------------

    public static final double INITIAL_SOIL_MOISTURE = 0.50;
    public static final double INITIAL_SOIL_QUALITY = 0.50;
    public static final double INITIAL_PLANT_HEALTH = 1.00;
    public static final double INITIAL_PLANT_HYDRATION = 0.50;

    public static final int MIN_BED_CAPACITY = 1;
    public static final int MAX_BED_CAPACITY = 10;
    public static final int MAX_BEDS = 10;

    public static final double SOIL_MOISTURE_SUNNY = -0.08;
    public static final double SOIL_MOISTURE_CLOUDY = -0.04;
    public static final double SOIL_MOISTURE_RAINY = 0.20;
    public static final double SOIL_MOISTURE_HEAT_WAVE_EXTRA = -0.05;
    public static final double SOIL_MOISTURE_EXTREME_HEAT_EXTRA = -0.10;
    /** A raised bed drains: above this moisture the soil loses some water every day. */
    public static final double SOIL_DRAINAGE_LIMIT = 0.80;
    public static final double SOIL_DRAINAGE_PER_DAY = 0.10;

    public static final double WATERING_SOIL_MOISTURE = 0.30;
    public static final double WATERING_PLANT_HYDRATION = 0.20;
    public static final double FERTILIZER_SOIL_QUALITY = 0.10;
    public static final double TILLER_SOIL_QUALITY = 0.25;
    public static final double HARVEST_SOIL_DEPLETION = 0.05;
    /** Soil quality that every living plant takes from its bed each day. */
    public static final double PLANT_DAILY_SOIL_USE = 0.003;

    public static final double HYDRATION_DRY_LIMIT = 0.30;
    public static final double HYDRATION_WATERLOGGED_LIMIT = 0.90;

    public static final double HEALTH_LOSS_DRY = 0.05;
    public static final double HEALTH_LOSS_WATERLOGGED = 0.03;
    public static final double HEALTH_LOSS_POOR_SOIL = 0.03;
    public static final double HEALTH_LOSS_PER_PEST_FACTOR = 0.10;   // severity * 0.10
    public static final double HEALTH_LOSS_HEAT_WAVE_LEAFY = 0.05;
    public static final double HEALTH_LOSS_COLD_SNAP_FRUITING = 0.05;
    /** Daily health loss of every plant during EXTREME_HEAT or FROST. */
    public static final double HEALTH_LOSS_EXTREME_TEMPERATURE = 0.10;
    public static final double HEALTH_RECOVERY = 0.02;

    public static final double PEST_APPEARANCE_PROBABILITY = 0.03;
    public static final double PEST_INITIAL_SEVERITY = 0.20;
    public static final double PEST_DAILY_GROWTH = 0.05;
    public static final double PEST_CONTROL_REDUCTION = 0.50;

    public static final double[] TEMPERATURE_RANGE_SUNNY = {22, 32};
    public static final double[] TEMPERATURE_RANGE_CLOUDY = {16, 24};
    public static final double[] TEMPERATURE_RANGE_RAINY = {12, 20};
    public static final double TEMPERATURE_OFFSET_MIN = -15;
    public static final double TEMPERATURE_OFFSET_MAX = 15;
    public static final double HEAT_WAVE_THRESHOLD = 35;
    public static final double COLD_SNAP_THRESHOLD = 5;
    public static final double EXTREME_HEAT_THRESHOLD = 40;
    public static final double FROST_THRESHOLD = 0;

    public static final int SECONDS_PER_DAY_1X = 4;
    public static final int SECONDS_PER_DAY_2X = 2;
    public static final int SECONDS_PER_DAY_4X = 1;
    public static final double SECONDS_PER_DAY_8X = 0.5;
}
