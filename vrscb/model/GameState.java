package vrscb.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** JSON-friendly snapshot of simulation data; it contains no JavaFX nodes. */
public final class GameState {
    public int schemaVersion = 1;
    public String backyardName;
    public int day;
    public String speed;
    public double elapsedInCurrentDay;
    public double currentDayLength;
    public String weatherType;
    public double temperature;
    public double sunnyPercent;
    public double cloudyPercent;
    public double rainyPercent;
    public double temperatureOffset;
    public double totalHarvestKg;
    public List<BedState> beds = new ArrayList<>();
    public List<HarvestState> harvestHistory = new ArrayList<>();

    public GameState() {
    }

    public void validate() {
        if (schemaVersion != 1) throw new IllegalArgumentException("Unsupported save version: " + schemaVersion);
        if (backyardName == null || backyardName.isBlank()) throw new IllegalArgumentException("Backyard name is missing.");
        if (day < 0) throw new IllegalArgumentException("Saved day cannot be negative.");
        SimulationSpeed.valueOf(required(speed, "simulation speed"));
        WeatherType.valueOf(required(weatherType, "weather type"));
        finiteRange(temperature, -100, 100, "temperature");
        if (!Double.isFinite(currentDayLength) || currentDayLength <= 0) {
            throw new IllegalArgumentException("Saved day length is invalid.");
        }
        finiteRange(elapsedInCurrentDay, 0, currentDayLength, "elapsed day time");
        finiteRange(temperatureOffset, Config.TEMPERATURE_OFFSET_MIN, Config.TEMPERATURE_OFFSET_MAX, "temperature offset");
        finiteRange(sunnyPercent, 0, 100, "sunny percentage");
        finiteRange(cloudyPercent, 0, 100, "cloudy percentage");
        finiteRange(rainyPercent, 0, 100, "rainy percentage");
        finiteRange(totalHarvestKg, 0, Double.MAX_VALUE, "total harvest");
        if (Math.abs(sunnyPercent + cloudyPercent + rainyPercent - 100) > 0.01) {
            throw new IllegalArgumentException("Saved weather percentages must add up to 100.");
        }
        if (beds == null || beds.size() > Config.MAX_BEDS) throw new IllegalArgumentException("Invalid saved bed list.");
        Set<Integer> bedIds = new HashSet<>();
        for (BedState bed : beds) {
            if (bed == null || bed.id < 1 || bed.id > Config.MAX_BEDS || !bedIds.add(bed.id)) {
                throw new IllegalArgumentException("Invalid or duplicate bed ID.");
            }
            if (bed.capacity < Config.MIN_BED_CAPACITY || bed.capacity > Config.MAX_BED_CAPACITY) {
                throw new IllegalArgumentException("Invalid capacity for Bed " + bed.id + ".");
            }
            finiteRange(bed.soilMoisture, 0, 1, "soil moisture");
            finiteRange(bed.soilQuality, 0, 1, "soil quality");
            if (bed.plants == null || bed.plants.size() > bed.capacity) {
                throw new IllegalArgumentException("Invalid plant list in Bed " + bed.id + ".");
            }
            Set<Integer> slots = new HashSet<>();
            for (PlantState plant : bed.plants) {
                if (plant == null || plant.slot < 0 || plant.slot >= bed.capacity || !slots.add(plant.slot)) {
                    throw new IllegalArgumentException("Invalid or duplicate plant slot in Bed " + bed.id + ".");
                }
                Species.valueOf(required(plant.species, "plant species"));
                GrowthStage.valueOf(required(plant.growthStage, "plant growth stage"));
                TemperatureState.valueOf(required(plant.temperatureState, "plant temperature state"));
                if (plant.age < 0 || plant.daysSinceHarvest < 0 || plant.remainingHarvests < 0) {
                    throw new IllegalArgumentException("Invalid plant age or harvest counters.");
                }
                finiteRange(plant.health, 0, 1, "plant health");
                finiteRange(plant.hydration, 0, 1, "plant hydration");
                if (plant.pests == null) throw new IllegalArgumentException("Plant pest list is missing.");
                for (PestState pest : plant.pests) {
                    if (pest == null) throw new IllegalArgumentException("Invalid pest entry.");
                    PestType.valueOf(required(pest.type, "pest type"));
                    finiteRange(pest.severity, 0, 1, "pest severity");
                }
            }
        }
        if (harvestHistory == null) throw new IllegalArgumentException("Harvest history is missing.");
        double computedTotal = 0;
        for (HarvestState record : harvestHistory) {
            if (record == null) throw new IllegalArgumentException("Invalid harvest record.");
            required(record.plantName, "harvest plant name");
            Category.valueOf(required(record.category, "harvest category"));
            finiteRange(record.expectedYieldKg, 0, Double.MAX_VALUE, "expected yield");
            finiteRange(record.yieldKg, 0, record.expectedYieldKg, "actual yield");
            if (record.day < 0) throw new IllegalArgumentException("Harvest day cannot be negative.");
            computedTotal += record.yieldKg;
        }
        if (Math.abs(computedTotal - totalHarvestKg) > 0.01) {
            throw new IllegalArgumentException("Saved harvest total does not match the harvest history.");
        }
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Saved " + field + " is missing.");
        return value;
    }

    private static void finiteRange(double value, double min, double max, String field) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException("Saved " + field + " is invalid.");
        }
    }

    public static final class BedState {
        public int id;
        public int capacity;
        public double soilMoisture;
        public double soilQuality;
        public List<PlantState> plants = new ArrayList<>();
    }

    public static final class PlantState {
        public int slot;
        public String species;
        public int age;
        public double health;
        public double hydration;
        public String growthStage;
        public int remainingHarvests;
        public int daysSinceHarvest;
        public boolean regrowing;
        public int currentDay;
        public String temperatureState;
        public List<PestState> pests = new ArrayList<>();
    }

    public static final class PestState {
        public String type;
        public double severity;
    }

    public static final class HarvestState {
        public String plantName;
        public String category;
        public double expectedYieldKg;
        public double yieldKg;
        public int day;
    }
}
