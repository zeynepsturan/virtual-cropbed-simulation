package vrscb.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The virtual garden of the Gardener and the main container of the simulation
 * (FR-1 to FR-6, FR-15, FR-41, FR-46, FR-52).
 *
 * Creating a Backyard also creates its ControlPanel with default values, its WeatherManager
 * and its SimulationClock at day 0 in the PAUSED state (FR-1). The backyard owns (composition)
 * its raised beds and keeps the harvest history. Removing a bed or a plant keeps its harvest
 * records (FR-6, FR-10); only a reset clears the history (FR-41).
 *
 * All random behaviour (weather and pests) uses one shared Random, so a run can be reproduced
 * by passing a Random with a fixed seed (NFR-13).
 */
public class Backyard {

    private final String name;
    private final Random random;
    private final ControlPanel controlPanel;
    private final WeatherManager weatherManager;
    private final SimulationClock clock;
    private final List<RaisedBed> beds = new ArrayList<>();
    private final List<HarvestRecord> harvestHistory = new ArrayList<>();
    private PlantListener plantListener;

    /**
     * FR-1: an empty backyard with a ControlPanel (default weather settings, five tools, no tool
     * selected), a WeatherManager that reads its settings from the ControlPanel, and a
     * SimulationClock at day 0, PAUSED.
     *
     * @param name   name of the backyard; "Backyard" if null or blank
     * @param random the shared Random of the simulation; a seeded Random makes a run reproducible
     */
    public Backyard(String name, Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.name = (name == null || name.isBlank()) ? "Backyard" : name.trim();
        this.random = random;
        this.controlPanel = new ControlPanel();
        this.weatherManager = new WeatherManager(controlPanel, random);
        this.clock = new SimulationClock(weatherManager);
    }

    /** Same as {@link #Backyard(String, Random)} with an unseeded Random. */
    public Backyard(String name) {
        this(name, new Random());
    }

    // ------------------------------------------------------------------
    // Raised beds (UC-02, UC-03)
    // ------------------------------------------------------------------

    /**
     * FR-3, FR-4: adds a raised bed with the given capacity and one SoilModule. The bed gets the
     * lowest free number ("Bed 1", "Bed 2", ...), so a removed bed's number is used again.
     *
     * @throws GardenException if the capacity is not between 1 and 10 or the backyard already has
     *                         10 beds; nothing changes in that case (NFR-5)
     */
    public RaisedBed addBed(int capacity) {
        if (beds.size() >= Config.MAX_BEDS) {
            throw new GardenException("The backyard already has " + Config.MAX_BEDS
                    + " beds, which is the maximum. Remove a bed before adding a new one.");
        }
        int id = lowestFreeBedId();
        RaisedBed bed = new RaisedBed(id, capacity, this);
        beds.add(indexForId(id), bed);
        return bed;
    }

    /**
     * FR-6: removes the bed together with its SoilModule, its plants and their pests, and
     * unregisters them as observers. The harvest records of its plants stay in the history.
     * The confirmation dialog is shown by the GUI before this is called.
     *
     * @return false if the bed is not part of this backyard
     */
    public boolean removeBed(RaisedBed bed) {
        if (bed == null || !beds.contains(bed)) {
            return false;
        }
        bed.removeContents();
        beds.remove(bed);
        return true;
    }

    /** All beds, ordered by their number. */
    public List<RaisedBed> getBeds() {
        return Collections.unmodifiableList(beds);
    }

    public int getBedCount() {
        return beds.size();
    }

    /** The bed with the given number ("Bed 3" has number 3), or null. */
    public RaisedBed getBed(int id) {
        for (RaisedBed bed : beds) {
            if (bed.getId() == id) {
                return bed;
            }
        }
        return null;
    }

    /** The bed that contains the plant, or null (used by the HarvestingTool and the GUI). */
    public RaisedBed findBedOf(Plant plant) {
        for (RaisedBed bed : beds) {
            if (bed.contains(plant)) {
                return bed;
            }
        }
        return null;
    }

    private int lowestFreeBedId() {
        int id = 1;
        while (getBed(id) != null) {
            id++;
        }
        return id;
    }

    /** Position in the list that keeps the beds ordered by their number. */
    private int indexForId(int id) {
        int index = 0;
        while (index < beds.size() && beds.get(index).getId() < id) {
            index++;
        }
        return index;
    }

    // ------------------------------------------------------------------
    // Harvest history (FR-46, FR-52)
    // ------------------------------------------------------------------

    /** FR-46: called by the HarvestingTool after every harvest. */
    public void addHarvestRecord(HarvestRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("record must not be null");
        }
        harvestHistory.add(record);
    }

    /** Captures the simulation as plain data that can be persisted without view objects. */
    public GameState snapshot() {
        GameState state = new GameState();
        state.backyardName = name;
        state.day = clock.getDay();
        state.speed = clock.getSpeed().name();
        state.elapsedInCurrentDay = clock.getElapsedInCurrentDay();
        state.currentDayLength = clock.getCurrentDayLength();
        Weather weather = clock.getCurrentWeather();
        state.weatherType = weather.getType().name();
        state.temperature = weather.getTemperature();
        state.sunnyPercent = controlPanel.getPercentage(WeatherType.SUNNY);
        state.cloudyPercent = controlPanel.getPercentage(WeatherType.CLOUDY);
        state.rainyPercent = controlPanel.getPercentage(WeatherType.RAINY);
        state.temperatureOffset = controlPanel.getTemperatureOffset();
        state.totalHarvestKg = getTotalYieldKg();

        for (RaisedBed bed : beds) {
            GameState.BedState bedState = new GameState.BedState();
            bedState.id = bed.getId();
            bedState.capacity = bed.getCapacity();
            bedState.soilMoisture = bed.getSoil().getMoisture();
            bedState.soilQuality = bed.getSoil().getQuality();
            for (int slot = 0; slot < bed.getCapacity(); slot++) {
                Plant plant = bed.getPlantAt(slot);
                if (plant == null) continue;
                GameState.PlantState plantState = new GameState.PlantState();
                plantState.slot = slot;
                plantState.species = plant.getSpecies().name();
                plantState.age = plant.getAge();
                plantState.health = plant.getHealth();
                plantState.hydration = plant.getHydration();
                plantState.growthStage = plant.getGrowthStage().name();
                plantState.remainingHarvests = plant.getRemainingHarvests();
                plantState.daysSinceHarvest = plant.getDaysSinceHarvest();
                plantState.regrowing = plant.isRegrowing();
                plantState.currentDay = state.day;
                plantState.temperatureState = plant.getTemperatureState().name();
                for (Pest pest : plant.getPests()) {
                    GameState.PestState pestState = new GameState.PestState();
                    pestState.type = pest.getType().name();
                    pestState.severity = pest.getSeverity();
                    plantState.pests.add(pestState);
                }
                bedState.plants.add(plantState);
            }
            state.beds.add(bedState);
        }

        for (HarvestRecord record : harvestHistory) {
            GameState.HarvestState harvestState = new GameState.HarvestState();
            harvestState.plantName = record.plantName();
            harvestState.category = record.category().name();
            harvestState.expectedYieldKg = record.expectedYieldKg();
            harvestState.yieldKg = record.yieldKg();
            harvestState.day = record.day();
            state.harvestHistory.add(harvestState);
        }
        return state;
    }

    /** Rebuilds the model and its observer registrations from a validated snapshot. */
    public static Backyard restore(GameState state) {
        state.validate();
        Backyard backyard = new Backyard(state.backyardName);
        backyard.controlPanel.restoreWeatherSettings(state.sunnyPercent, state.cloudyPercent,
                state.rainyPercent, state.temperatureOffset);
        Weather weather = new Weather(WeatherType.valueOf(state.weatherType), state.temperature);
        backyard.weatherManager.restoreCurrentWeather(weather);
        backyard.clock.restoreState(state.day, SimulationSpeed.valueOf(state.speed),
                state.elapsedInCurrentDay, state.currentDayLength);

        for (GameState.BedState bedState : state.beds) {
            RaisedBed bed = backyard.addRestoredBed(bedState.id, bedState.capacity);
            bed.getSoil().restoreState(bedState.soilMoisture, bedState.soilQuality, weather);
            for (GameState.PlantState plantState : bedState.plants) {
                Plant plant = bed.addPlant(Species.valueOf(plantState.species), plantState.slot);
                plant.restoreState(plantState);
            }
        }
        for (GameState.HarvestState record : state.harvestHistory) {
            backyard.addHarvestRecord(new HarvestRecord(record.plantName, Category.valueOf(record.category),
                    record.expectedYieldKg, record.yieldKg, record.day));
        }
        return backyard;
    }

    private RaisedBed addRestoredBed(int id, int capacity) {
        if (beds.size() >= Config.MAX_BEDS || id < 1 || id > Config.MAX_BEDS || getBed(id) != null) {
            throw new IllegalArgumentException("Invalid saved bed ID: " + id);
        }
        RaisedBed bed = new RaisedBed(id, capacity, this);
        beds.add(indexForId(id), bed);
        return bed;
    }

    /** FR-52: all harvest records, oldest first. */
    public List<HarvestRecord> getHarvestHistory() {
        return Collections.unmodifiableList(harvestHistory);
    }

    /** FR-52: total actual yield of all harvests in kilograms. */
    public double getTotalYieldKg() {
        double total = 0.0;
        for (HarvestRecord record : harvestHistory) {
            total += record.yieldKg();
        }
        return total;
    }

    // ------------------------------------------------------------------
    // Reset (UC-17)
    // ------------------------------------------------------------------

    /**
     * FR-41: the clock goes back to day 0 (PAUSED), all plants and pests are removed, the
     * harvest history is cleared and every bed gets its initial soil values back. The beds and
     * their capacities are kept. The confirmation dialog is shown by the GUI before this is called.
     */
    public void reset() {
        clock.reset();
        for (RaisedBed bed : beds) {
            bed.reset();
        }
        harvestHistory.clear();
    }

    /** Starts a fresh backyard while keeping this model instance and its UI observers. */
    public void createNewBackyard() {
        for (RaisedBed bed : new ArrayList<>(beds)) {
            removeBed(bed);
        }
        // FR-1: a new backyard has a new clock, so the speed is the default 1x again.
        clock.setSpeed(SimulationSpeed.X1);
        reset();
        controlPanel.resetWeatherSettings();
        weatherManager.generateWeather();
    }

    // ------------------------------------------------------------------
    // Plant death (FR-15)
    // ------------------------------------------------------------------

    /**
     * FR-15: the listener is told when a plant dies, so the GUI can inform the Gardener.
     *
     * The call happens while the clock is notifying its observers, i.e. inside
     * {@link SimulationClock#update(double)} or {@link SimulationClock#advanceOneDay()}. The
     * listener should therefore only remember the plant (or show a non-blocking message); a
     * blocking dialog such as Alert.showAndWait() is not allowed during a JavaFX animation.
     * The bed of the plant can be found with {@link #findBedOf(Plant)}.
     */
    public void setPlantListener(PlantListener listener) {
        this.plantListener = listener;
    }

    /** Every plant created by a bed of this backyard reports its death here. */
    void plantDied(Plant plant) {
        if (plantListener != null) {
            plantListener.onPlantDied(plant);
        }
    }

    /** The shared Random, used by the beds when they create plants (pest appearance, NFR-13). */
    Random getRandom() {
        return random;
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public String getName() {
        return name;
    }

    /** The control panel: weather settings and gardening tools (FR-28 to FR-30, FR-42 to FR-44). */
    public ControlPanel getControlPanel() {
        return controlPanel;
    }

    /** The clock: day, state, speed, pause / resume / advance (FR-35 to FR-41, FR-50). */
    public SimulationClock getClock() {
        return clock;
    }

    /** The weather manager: current weather (FR-50); objects can register as weather observers. */
    public WeatherManager getWeatherManager() {
        return weatherManager;
    }

    @Override
    public String toString() {
        return name + " (" + beds.size() + " beds, " + clock + ")";
    }
}
