package vrscb.model;

/**
 * Behaviour that depends on the category of a plant (Table 3-2). Each of the six
 * category interfaces (Fruiting, Leafy, ...) only says which category it is, and
 * the numbers come from {@link Config}. There is no "if category == ..." anywhere (NFR-16).
 */
public interface PlantCategory {

    Category getCategory();

    default boolean isRepeatHarvest() {
        return Config.category(getCategory()).repeatHarvest();
    }

    default int getHarvestsPerPlant() {
        return Config.category(getCategory()).harvestsPerPlant();
    }

    /** Stage after a harvest, or null for single-harvest categories. */
    default GrowthStage getStageAfterHarvest() {
        return Config.category(getCategory()).stageAfterHarvest();
    }

    default int getRegrowthDays() {
        return Config.category(getCategory()).regrowthDays();
    }

    default double getSoilQualityNeed() {
        return Config.category(getCategory()).soilQualityNeed();
    }

    /**
     * Daily health loss caused by the temperature state (FR-34). Most categories are not
     * affected; Leafy (heat wave) and Fruiting (cold snap) override this.
     */
    default double getTemperatureDamage(TemperatureState state) {
        return 0.0;
    }
}
