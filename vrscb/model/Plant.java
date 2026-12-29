package vrscb.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A plant in a raised bed (FR-7 to FR-16, FR-23 to FR-25, FR-34, FR-45 to FR-49).
 *
 * Health, hydration and growth stage are private and change only inside this class (NFR-17).
 * Species-specific numbers come from {@link Config}; category-specific behaviour comes from the
 * category interfaces (Fruiting, Leafy, ...). There is no instanceof or category switch (NFR-16).
 *
 * Order of work in {@link #dayPassed(int)} (UC-16):
 * 1. DEAD or HARVESTED plants do nothing (FR-16).
 * 2. age + 1 and growth stage (FR-11, FR-12, FR-49).
 * 3. hydration = average(hydration, soil moisture) (FR-17).
 * 4. pests: existing ones grow, then new ones may attach (FR-24, FR-25).
 * 5. health loss or recovery, and death (FR-13, FR-14, FR-15, FR-34).
 * The SimulationClock must update the soil moisture BEFORE it notifies the plants.
 */
public abstract class Plant implements TimeObserver, WeatherObserver, PlantCategory {

    private static final double EPSILON = 1e-9;

    private final Species species;
    private final SoilReader soil;
    private final Random random;
    private final PlantListener listener;
    private final List<Pest> pests = new ArrayList<>();

    private int age = 0;
    private double health = Config.INITIAL_PLANT_HEALTH;
    private double hydration = Config.INITIAL_PLANT_HYDRATION;
    private GrowthStage growthStage = GrowthStage.SEED;
    private int remainingHarvests;
    private int daysSinceHarvest = 0;
    private boolean regrowing = false;
    private int currentDay = 0;
    private TemperatureState temperatureState = TemperatureState.NORMAL;

    /**
     * @param species  the species (its numbers are read from Config)
     * @param soil     the soil of the bed this plant lives in
     * @param random   the shared Random of the simulation (for pest appearance, NFR-13)
     * @param listener told when the plant dies; may be null
     */
    protected Plant(Species species, SoilReader soil, Random random, PlantListener listener) {
        if (Config.species(species).category() != getCategory()) {
            throw new IllegalStateException(species + " does not match the category interface of its class");
        }
        this.species = species;
        this.soil = soil;
        this.random = random;
        this.listener = listener;
        this.remainingHarvests = getHarvestsPerPlant();
    }

    // ------------------------------------------------------------------
    // Time and weather
    // ------------------------------------------------------------------

    @Override
    public void dayPassed(int day) {
        currentDay = day;
        if (!isActive()) {
            return;                                   // DEAD or HARVESTED: nothing changes (FR-16)
        }
        age++;
        updateGrowthStage();
        hydration = clamp((hydration + soil.getMoisture()) / 2.0);
        growPests();
        attachNewPests();
        updateHealth();
    }

    /** Only stores the temperature state; the damage is applied once a day in dayPassed. */
    @Override
    public void weatherChanged(Weather weather) {
        if (!isActive()) {
            return;
        }
        temperatureState = weather.getTemperatureState() == null
                ? TemperatureState.NORMAL : weather.getTemperatureState();
    }

    private void updateGrowthStage() {
        if (regrowing) {                                         // FR-49
            daysSinceHarvest++;
            if (daysSinceHarvest >= getRegrowthDays()) {
                regrowing = false;
                growthStage = GrowthStage.MATURE;
            }
            return;
        }
        growthStage = stageForAge(age);                          // FR-12
    }

    private GrowthStage stageForAge(int days) {
        Config.SpeciesData data = Config.species(species);
        if (days >= data.matureFrom()) {
            return GrowthStage.MATURE;
        }
        if (days <= data.seedEnd()) {
            return GrowthStage.SEED;
        }
        if (days <= data.seedlingEnd()) {
            return GrowthStage.SEEDLING;
        }
        if (days <= data.vegetativeEnd()) {
            return GrowthStage.VEGETATIVE;
        }
        return GrowthStage.FLOWERING;
    }

    private void growPests() {
        for (Pest pest : pests) {
            pest.grow();                                         // FR-25
        }
    }

    private void attachNewPests() {
        for (PestType type : PestType.values()) {                // FR-24
            if (type.attacks(getCategory()) && !hasPestOfType(type)
                    && random.nextDouble() < Config.PEST_APPEARANCE_PROBABILITY) {
                pests.add(type.create());
            }
        }
    }

    /**
     * The conditions that take health from this plant now (FR-13), in words for the Gardener,
     * for example "too dry" or "heat wave". Empty when the plant recovers health (FR-14).
     * The daily health update uses the same rules, so the GUI always shows the real reason.
     */
    public List<String> getHealthProblems() {
        List<String> problems = new ArrayList<>();
        if (isDead()) {
            return problems;
        }
        if (hydration < Config.HYDRATION_DRY_LIMIT) problems.add("too dry");
        if (hydration > Config.HYDRATION_WATERLOGGED_LIMIT) problems.add("too wet");
        if (isSoilInsufficient()) problems.add("soil too poor");
        if (!pests.isEmpty()) problems.add("pests");
        if (getTemperatureDamage(temperatureState) > 0) {                   // FR-34
            problems.add(temperatureState.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '));
        }
        return problems;
    }

    /**
     * The coldest and the hottest temperature at which this plant loses health (FR-34), from the
     * rules of its category: {coldLimit, hotLimit}. Between the two it is not harmed.
     */
    public double[] getHarmfulTemperatures() {
        double cold = getTemperatureDamage(TemperatureState.COLD_SNAP) > 0
                ? Config.COLD_SNAP_THRESHOLD : Config.FROST_THRESHOLD;
        double hot = getTemperatureDamage(TemperatureState.HEAT_WAVE) > 0
                ? Config.HEAT_WAVE_THRESHOLD : Config.EXTREME_HEAT_THRESHOLD;
        return new double[] {cold, hot};
    }

    private void updateHealth() {
        double loss = 0.0;
        if (hydration < Config.HYDRATION_DRY_LIMIT) {
            loss += Config.HEALTH_LOSS_DRY;
        }
        if (hydration > Config.HYDRATION_WATERLOGGED_LIMIT) {
            loss += Config.HEALTH_LOSS_WATERLOGGED;
        }
        if (isSoilInsufficient()) {
            loss += Config.HEALTH_LOSS_POOR_SOIL;
        }
        for (Pest pest : pests) {
            loss += pest.getSeverity() * Config.HEALTH_LOSS_PER_PEST_FACTOR;
        }
        loss += getTemperatureDamage(temperatureState);                     // FR-34

        if (!getHealthProblems().isEmpty()) {
            health = clamp(health - loss);
        } else {
            health = clamp(health + Config.HEALTH_RECOVERY);                 // FR-14
        }

        if (health <= EPSILON) {
            die();
        }
    }

    private void die() {
        health = 0.0;
        growthStage = GrowthStage.DEAD;                          // FR-15
        pests.clear();
        regrowing = false;
        if (listener != null) {
            listener.onPlantDied(this);
        }
    }

    // ------------------------------------------------------------------
    // Actions of the Gardener's tools
    // ------------------------------------------------------------------

    /** WateringCan (FR-18): hydration + 0.20. A DEAD plant does not change (FR-16). */
    public void water() {
        if (!isActive()) {
            return;
        }
        hydration = clamp(hydration + Config.WATERING_PLANT_HYDRATION);
    }

    /**
     * HarvestingTool (FR-45 to FR-48). If the plant cannot be harvested a {@link PlantException}
     * with a message for the Gardener is thrown and the plant stays unchanged.
     * The soil quality is NOT reduced here; the HarvestingTool does that (FR-46).
     */
    public HarvestResult harvest() {
        if (growthStage == GrowthStage.DEAD) {
            throw new PlantException("This plant is dead and cannot be harvested. Remove it from the bed.");
        }
        if (growthStage == GrowthStage.HARVESTED) {
            throw new PlantException("This plant has already been harvested.");
        }
        if (growthStage != GrowthStage.MATURE) {
            int days = getDaysUntilMature();
            throw new PlantException("This plant is not ready for harvest. It will be mature in "
                    + days + (days == 1 ? " day." : " days."));
        }

        double expected = Config.species(species).expectedYieldKg() / getHarvestsPerPlant();
        double yield = expected * health;
        HarvestRecord record = new HarvestRecord(species.getDisplayName(), getCategory(), expected, yield, currentDay);
        remainingHarvests--;

        boolean removable;
        if (!isRepeatHarvest() || remainingHarvests <= 0) {      // FR-47
            growthStage = GrowthStage.HARVESTED;
            pests.clear();
            removable = true;
        } else {                                                 // FR-48
            growthStage = getStageAfterHarvest();
            regrowing = true;
            daysSinceHarvest = 0;
            removable = false;
        }
        return new HarvestResult(record, removable);
    }

    // ------------------------------------------------------------------
    // Pests
    // ------------------------------------------------------------------

    /**
     * Attaches a pest. Returns false (and changes nothing) if the plant is DEAD or HARVESTED,
     * the pest does not attack this category, or the plant already has a pest of that type.
     */
    public boolean addPest(Pest pest) {
        if (!isActive() || !pest.attacks(getCategory()) || hasPestOfType(pest.getType())) {
            return false;
        }
        pests.add(pest);
        return true;
    }

    public boolean removePest(Pest pest) {
        return pests.remove(pest);
    }

    /**
     * PestControlTool (FR-26): reduces every pest by the given amount and removes the ones that are gone.
     * Returns true if the plant had at least one pest.
     */
    public boolean treatPests(double amount) {
        if (pests.isEmpty()) {
            return false;
        }
        for (Pest pest : pests) {
            pest.reduce(amount);
        }
        pests.removeIf(Pest::isGone);
        return true;
    }

    public boolean hasPests() {
        return !pests.isEmpty();
    }

    private boolean hasPestOfType(PestType type) {
        for (Pest pest : pests) {
            if (pest.getType() == type) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Getters (the GUI only reads)
    // ------------------------------------------------------------------

    public Species getSpecies() {
        return species;
    }

    public String getName() {
        return species.getDisplayName();
    }

    public int getAge() {
        return age;
    }

    public double getHealth() {
        return health;
    }

    public double getHydration() {
        return hydration;
    }

    public GrowthStage getGrowthStage() {
        return growthStage;
    }

    public int getRemainingHarvests() {
        return remainingHarvests;
    }

    public int getDaysSinceHarvest() {
        return daysSinceHarvest;
    }

    public double getExpectedYieldKg() {
        return Config.species(species).expectedYieldKg();
    }

    public TemperatureState getTemperatureState() {
        return temperatureState;
    }

    public List<Pest> getPests() {
        return Collections.unmodifiableList(pests);
    }

    void restoreState(GameState.PlantState state) {
        if (state.age < 0 || state.daysSinceHarvest < 0 || state.remainingHarvests < 0
                || !Double.isFinite(state.health) || state.health < 0 || state.health > 1
                || !Double.isFinite(state.hydration) || state.hydration < 0 || state.hydration > 1) {
            throw new IllegalArgumentException("Invalid saved plant state.");
        }
        age = state.age;
        health = state.health;
        hydration = state.hydration;
        growthStage = GrowthStage.valueOf(state.growthStage);
        remainingHarvests = state.remainingHarvests;
        daysSinceHarvest = state.daysSinceHarvest;
        regrowing = state.regrowing;
        currentDay = state.currentDay;
        temperatureState = TemperatureState.valueOf(state.temperatureState);
        pests.clear();
        for (GameState.PestState pestState : state.pests) {
            Pest pest = PestType.valueOf(pestState.type).create();
            pest.restoreSeverity(pestState.severity);
            if (!addPest(pest)) {
                throw new IllegalArgumentException("Invalid saved pest for " + getName() + ".");
            }
        }
    }

    public boolean isDead() {
        return growthStage == GrowthStage.DEAD;
    }

    public boolean isRegrowing() {
        return regrowing;
    }

    /** True if the soil quality of the bed is below what this plant needs (warning in the plant tooltip, FR-22). */
    public boolean isSoilInsufficient() {
        return soil.getQuality() < getSoilQualityNeed();
    }

    /** Days until the plant is MATURE (also while it regrows after a harvest). 0 if it is MATURE. */
    public int getDaysUntilMature() {
        if (growthStage == GrowthStage.MATURE) {
            return 0;
        }
        if (regrowing) {
            return Math.max(1, getRegrowthDays() - daysSinceHarvest);
        }
        return Math.max(1, Config.species(species).matureFrom() - age);
    }

    // ------------------------------------------------------------------

    /** A plant that is neither DEAD nor HARVESTED. */
    private boolean isActive() {
        return growthStage != GrowthStage.DEAD && growthStage != GrowthStage.HARVESTED;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    @Override
    public String toString() {
        return String.format("%s [%s, age %d, health %.2f, hydration %.2f]",
                getName(), growthStage, age, health, hydration);
    }
}
