package vrscb.tests;

import com.google.gson.Gson;
import vrscb.model.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Tests of the garden management of the Gardener: beds, weather settings, simulation clock and
 * gardening tools (FR-1 to FR-6, FR-18 to FR-21, FR-26 to FR-33, FR-35 to FR-44, FR-53, SC-3).
 * Plain Java, no JUnit. Run from the repository root:
 *   javac -d out vrscb/model/*.java vrscb/tests/GardenManagementTests.java
 *   java -cp out vrscb.tests.GardenManagementTests
 */
public class GardenManagementTests {

    static int passed = 0, failed = 0;

    static void check(boolean ok, String name) {
        if (ok) { passed++; } else { failed++; System.out.println("FAIL: " + name); }
    }

    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    /** True if the code throws a GardenException (FR-53: a rejected operation says why). */
    static boolean rejected(Runnable code) {
        try {
            code.run();
            return false;
        } catch (GardenException e) {
            return e.getMessage() != null && !e.getMessage().isBlank();
        }
    }

    static Backyard backyard() {
        return new Backyard("Test", new Random(42));
    }

    // ------------------------------------------------------------------
    // Backyard and beds (FR-1 to FR-6)
    // ------------------------------------------------------------------

    static void testNewBackyard() {
        Backyard yard = backyard();
        check(yard.getBeds().isEmpty(), "a new backyard has no beds (FR-1)");
        check(yard.getClock().getDay() == 0, "a new backyard starts at day 0 (FR-1)");
        check(yard.getClock().getState() == SimulationState.PAUSED, "a new backyard is PAUSED (FR-1)");
        check(yard.getControlPanel() != null, "a new backyard has a ControlPanel (FR-1)");
        check(yard.getHarvestHistory().isEmpty() && near(yard.getTotalYieldKg(), 0), "no harvest history at the start");
    }

    static void testAddBedAndSoil() {
        Backyard yard = backyard();
        RaisedBed bed = yard.addBed(4);
        check(bed.getCapacity() == 4 && yard.getBedCount() == 1, "bed with capacity 4 (FR-3)");
        check(bed.getName().equals("Bed 1"), "first bed is Bed 1");
        check(near(bed.getSoil().getMoisture(), Config.INITIAL_SOIL_MOISTURE)
            && near(bed.getSoil().getQuality(), Config.INITIAL_SOIL_QUALITY), "bed has a soil with the initial values (FR-3)");
        check(yard.addBed(1).getName().equals("Bed 2"), "second bed is Bed 2");
    }

    static void testBedCapacityRules() {
        Backyard yard = backyard();
        check(rejected(() -> yard.addBed(0)), "capacity 0 is rejected (FR-4)");
        check(rejected(() -> yard.addBed(11)), "capacity 11 is rejected (FR-4)");
        check(rejected(() -> yard.addBed(-3)), "negative capacity is rejected (FR-4)");
        check(rejected(() -> RaisedBed.parseCapacity("abc")), "text is rejected (FR-4, NFR-4)");
        check(rejected(() -> RaisedBed.parseCapacity("")), "empty text is rejected (NFR-4)");
        check(rejected(() -> RaisedBed.parseCapacity("3.5")), "decimal number is rejected (FR-4)");
        check(RaisedBed.parseCapacity(" 7 ") == 7, "spaces around a capacity are accepted");
        check(yard.getBedCount() == 0, "rejected beds are not added (NFR-5)");
        for (int i = 0; i < Config.MAX_BEDS; i++) {
            yard.addBed(2);
        }
        check(yard.getBedCount() == 10, "ten beds are possible");
        check(rejected(() -> yard.addBed(2)), "an eleventh bed is rejected (FR-4)");
        check(yard.getBedCount() == 10, "still ten beds after the rejection");
    }

    static void testChangeCapacity() {
        Backyard yard = backyard();
        RaisedBed bed = yard.addBed(3);
        bed.addPlant(Species.TOMATO);
        bed.addPlant(Species.CARROT);
        bed.setCapacity(5);
        check(bed.getCapacity() == 5, "capacity can grow (FR-5)");
        check(rejected(() -> bed.setCapacity(1)), "capacity below the number of plants is rejected (FR-5)");
        check(bed.getCapacity() == 5 && bed.getPlantCount() == 2, "nothing changed after the rejection");
        bed.setCapacity(2);
        check(bed.getCapacity() == 2, "capacity equal to the number of plants is allowed");
        check(rejected(() -> bed.setCapacity(11)), "capacity 11 is rejected");
    }

    static void testFullBed() {
        Backyard yard = backyard();
        RaisedBed bed = yard.addBed(2);
        bed.addPlant(Species.BEAN);
        bed.addPlant(Species.PEA);
        check(bed.isFull(), "bed with 2 plants and capacity 2 is full");
        check(rejected(() -> bed.addPlant(Species.MINT)), "a plant in a full bed is rejected (FR-9)");
        check(bed.getPlantCount() == 2, "no plant was added to the full bed");
        try {
            bed.addPlant(Species.MINT);
        } catch (GardenException e) {
            check(e.getMessage().contains("Bed 1") && e.getMessage().contains("full"),
                "the message names the bed and says it is full (NFR-2)");
        }
    }

    static void testRemoveBedFreesNumberAndObservers() {
        Backyard yard = backyard();
        RaisedBed first = yard.addBed(3);
        yard.addBed(3);
        int timeObserversBefore = yard.getClock().getObserverCount();
        first.addPlant(Species.TOMATO);
        check(yard.getClock().getObserverCount() > timeObserversBefore, "a plant registers as time observer");
        check(yard.removeBed(first), "a bed can be removed (FR-6)");
        check(yard.getBedCount() == 1, "one bed left");
        check(yard.getClock().getObserverCount() == timeObserversBefore - 1,
            "the removed bed, its soil and its plants are no observers any more (FR-6)");
        check(yard.addBed(2).getName().equals("Bed 1"), "the number of a removed bed is used again");
        check(!yard.removeBed(first), "a bed that is already removed cannot be removed twice");
    }

    // ------------------------------------------------------------------
    // Weather (FR-28 to FR-33, SC-3)
    // ------------------------------------------------------------------

    static void testDefaultWeatherSettings() {
        ControlPanel panel = backyard().getControlPanel();
        check(near(panel.getPercentage(WeatherType.SUNNY), 40), "default sunny 40 %");
        check(near(panel.getPercentage(WeatherType.CLOUDY), 35), "default cloudy 35 %");
        check(near(panel.getPercentage(WeatherType.RAINY), 25), "default rainy 25 %");
        check(near(panel.getTemperatureOffset(), 0), "default temperature offset 0");
    }

    static void testWeatherSettingsAreScaled() {
        ControlPanel panel = backyard().getControlPanel();
        panel.setWeather(50, 50, 50, 0);
        double sum = panel.getPercentage(WeatherType.SUNNY) + panel.getPercentage(WeatherType.CLOUDY)
            + panel.getPercentage(WeatherType.RAINY);
        check(near(sum, 100), "percentages are scaled to 100 (FR-29)");
        panel.setWeather(0, 0, 0, 0);
        check(near(panel.getPercentage(WeatherType.SUNNY), 33) && near(panel.getPercentage(WeatherType.CLOUDY), 33)
            && near(panel.getPercentage(WeatherType.RAINY), 34), "all zero becomes 33, 33, 34 (FR-29)");
        panel.setWeather(20, 0, 0, 0);
        check(near(panel.getPercentage(WeatherType.SUNNY), 100), "a single value is scaled to 100");
    }

    static void testWeatherSettingsValidation() {
        ControlPanel panel = backyard().getControlPanel();
        panel.setWeather(10, 20, 70, 3);
        check(rejected(() -> panel.setWeather(-1, 50, 50, 0)), "negative percentage is rejected (FR-30)");
        check(rejected(() -> panel.setWeather(101, 0, 0, 0)), "percentage above 100 is rejected (FR-30)");
        check(rejected(() -> panel.setWeather(10, 10, 10, 16)), "offset +16 is rejected (FR-30)");
        check(rejected(() -> panel.setWeather(10, 10, 10, -15.5)), "offset -15.5 is rejected (FR-30)");
        check(near(panel.getPercentage(WeatherType.RAINY), 70) && near(panel.getTemperatureOffset(), 3),
            "rejected settings change nothing (NFR-5)");
        panel.setWeather(10, 10, 10, 15);
        panel.setWeather(10, 10, 10, -15);
        check(near(panel.getTemperatureOffset(), -15), "offsets -15 and +15 are allowed");
        check(near(ControlPanel.parseTemperatureOffset("+4"), 4), "+4 is parsed");
        check(near(ControlPanel.parseTemperatureOffset("-2.5 °C"), -2.5), "-2.5 °C is parsed");
        check(rejected(() -> ControlPanel.parseTemperatureOffset("warm")), "text offset is rejected (NFR-4)");
        check(rejected(() -> ControlPanel.parseTemperatureOffset("50")), "offset 50 is rejected");
    }

    /** SC-3: over many days the shares of the weather types match the settings. */
    static void testWeatherDistribution() {
        Backyard yard = backyard();
        Map<WeatherType, Integer> counts = new EnumMap<>(WeatherType.class);
        int days = 10000;
        for (int i = 0; i < days; i++) {
            Weather weather = yard.getWeatherManager().generateWeather();
            counts.merge(weather.getType(), 1, Integer::sum);
        }
        double sunny = counts.getOrDefault(WeatherType.SUNNY, 0) * 100.0 / days;
        double cloudy = counts.getOrDefault(WeatherType.CLOUDY, 0) * 100.0 / days;
        double rainy = counts.getOrDefault(WeatherType.RAINY, 0) * 100.0 / days;
        check(Math.abs(sunny - 40) < 2, "about 40 % sunny days but " + sunny);
        check(Math.abs(cloudy - 35) < 2, "about 35 % cloudy days but " + cloudy);
        check(Math.abs(rainy - 25) < 2, "about 25 % rainy days but " + rainy);
    }

    static void testWeatherTypeWithZeroPercentNeverHappens() {
        Backyard yard = backyard();
        yard.getControlPanel().setWeather(0, 60, 40, 0);
        boolean sunnySeen = false;
        for (int i = 0; i < 2000; i++) {
            sunnySeen |= yard.getWeatherManager().generateWeather().getType() == WeatherType.SUNNY;
        }
        check(!sunnySeen, "a weather type with 0 % never happens (FR-31)");
    }

    static void testTemperatureRangesAndStates() {
        Backyard yard = backyard();
        ControlPanel panel = yard.getControlPanel();
        boolean rangesOk = true;
        for (int i = 0; i < 3000; i++) {
            Weather w = yard.getWeatherManager().generateWeather();
            double[] range = w.getType() == WeatherType.SUNNY ? Config.TEMPERATURE_RANGE_SUNNY
                : w.getType() == WeatherType.CLOUDY ? Config.TEMPERATURE_RANGE_CLOUDY : Config.TEMPERATURE_RANGE_RAINY;
            rangesOk &= w.getTemperature() >= range[0] && w.getTemperature() <= range[1];
        }
        check(rangesOk, "the temperature stays in the range of the weather type without an offset (FR-32)");

        panel.setWeather(100, 0, 0, 10);
        boolean heatSeen = false;
        for (int i = 0; i < 2000; i++) {
            heatSeen |= yard.getWeatherManager().generateWeather().getTemperatureState() == TemperatureState.HEAT_WAVE;
        }
        check(heatSeen, "a heat wave can happen with sunny days and +10 °C (FR-32)");

        panel.setWeather(0, 0, 100, -10);
        boolean coldSeen = false;
        for (int i = 0; i < 2000; i++) {
            coldSeen |= yard.getWeatherManager().generateWeather().getTemperatureState() == TemperatureState.COLD_SNAP;
        }
        check(coldSeen, "a cold snap can happen with rainy days and -10 °C (FR-32)");
        check(Weather.temperatureStateFor(35) == TemperatureState.HEAT_WAVE, "35 °C is a heat wave");
        check(Weather.temperatureStateFor(34.9) == TemperatureState.NORMAL, "34.9 °C is normal");
        check(Weather.temperatureStateFor(5) == TemperatureState.COLD_SNAP, "5 °C is a cold snap");
        check(Weather.temperatureStateFor(5.1) == TemperatureState.NORMAL, "5.1 °C is normal");
        check(Weather.temperatureStateFor(39.9) == TemperatureState.HEAT_WAVE, "39.9 °C is a heat wave");
        check(Weather.temperatureStateFor(40) == TemperatureState.EXTREME_HEAT, "40 °C is extreme heat");
        check(Weather.temperatureStateFor(0.1) == TemperatureState.COLD_SNAP, "0.1 °C is a cold snap");
        check(Weather.temperatureStateFor(0) == TemperatureState.FROST, "0 °C is frost");

        panel.setWeather(100, 0, 0, 15);
        boolean extremeSeen = false;
        for (int i = 0; i < 2000; i++) {
            extremeSeen |= yard.getWeatherManager().generateWeather().getTemperatureState() == TemperatureState.EXTREME_HEAT;
        }
        check(extremeSeen, "extreme heat can happen with sunny days and +15 °C");
        panel.setWeather(0, 0, 100, -15);
        boolean frostSeen = false;
        for (int i = 0; i < 2000; i++) {
            frostSeen |= yard.getWeatherManager().generateWeather().getTemperatureState() == TemperatureState.FROST;
        }
        check(frostSeen, "frost can happen with rainy days and -15 °C");
    }

    /** FR-13, FR-14: the GUI shows why a plant loses health. */
    static void testHealthProblems() {
        Backyard yard = backyard();
        yard.getControlPanel().setWeather(0, 100, 0, 0);
        RaisedBed tilled = yard.addBed(1);
        tilled.getSoil().till();
        Plant bean = tilled.addPlant(Species.BEAN);
        RaisedBed poor = yard.addBed(1);
        Plant tomato = poor.addPlant(Species.TOMATO);
        yard.getClock().advanceOneDay();
        check(bean.getHealthProblems().isEmpty() && bean.getHealth() == 1.0, "a plant without problems has none: " + bean.getHealthProblems());
        check(tomato.getHealthProblems().contains("soil too poor") && tomato.getHealth() < 1.0,
                "a tomato in an untilled bed shows 'soil too poor': " + tomato.getHealthProblems());

        yard.getControlPanel().setWeather(100, 0, 0, 15);
        boolean extreme = false;
        for (int day = 0; day < 20 && !extreme; day++) {
            yard.getClock().advanceOneDay();
            extreme = yard.getClock().getCurrentWeather().getTemperatureState() == TemperatureState.EXTREME_HEAT;
        }
        check(extreme && bean.getHealthProblems().contains("extreme heat"), "extreme heat is shown as a problem: " + bean.getHealthProblems());
    }

    /** FR-34: which plants lose health in which temperature state. */
    static void testTemperatureDamage() {
        Backyard yard = backyard();
        RaisedBed bed = yard.addBed(3);
        Plant lettuce = bed.addPlant(Species.LETTUCE);
        Plant tomato = bed.addPlant(Species.TOMATO);
        Plant carrot = bed.addPlant(Species.CARROT);
        double loss = Config.HEALTH_LOSS_EXTREME_TEMPERATURE;
        check(near(lettuce.getTemperatureDamage(TemperatureState.HEAT_WAVE), Config.HEALTH_LOSS_HEAT_WAVE_LEAFY)
                && near(tomato.getTemperatureDamage(TemperatureState.HEAT_WAVE), 0)
                && near(carrot.getTemperatureDamage(TemperatureState.HEAT_WAVE), 0), "a heat wave harms only leafy plants");
        check(near(tomato.getTemperatureDamage(TemperatureState.COLD_SNAP), Config.HEALTH_LOSS_COLD_SNAP_FRUITING)
                && near(lettuce.getTemperatureDamage(TemperatureState.COLD_SNAP), 0), "a cold snap harms only fruiting plants");
        for (Plant p : bed.getPlants()) {
            check(near(p.getTemperatureDamage(TemperatureState.EXTREME_HEAT), loss)
                    && near(p.getTemperatureDamage(TemperatureState.FROST), loss), p.getName() + " is harmed by extreme heat and frost");
            check(near(p.getTemperatureDamage(TemperatureState.NORMAL), 0), p.getName() + " is not harmed on a normal day");
        }
        check(java.util.Arrays.equals(lettuce.getHarmfulTemperatures(), new double[] {0, 35})
                && java.util.Arrays.equals(tomato.getHarmfulTemperatures(), new double[] {5, 40})
                && java.util.Arrays.equals(carrot.getHarmfulTemperatures(), new double[] {0, 40}),
                "the harmful temperatures follow the category rules (lettuce 0/35, tomato 5/40, carrot 0/40)");
        check(near(new Weather(WeatherType.SUNNY, 42).getSoilMoistureChange(),
                Config.SOIL_MOISTURE_SUNNY + Config.SOIL_MOISTURE_EXTREME_HEAT_EXTRA), "extreme heat dries the soil faster");
    }

    // ------------------------------------------------------------------
    // Simulation clock (FR-35 to FR-41)
    // ------------------------------------------------------------------

    static void testClockRunsAtTheSelectedSpeed() {
        Backyard yard = backyard();
        SimulationClock clock = yard.getClock();
        check(!clock.update(10), "a PAUSED clock does not advance (FR-39)");
        check(clock.getDay() == 0, "still day 0 while PAUSED");
        clock.resume();
        check(!clock.update(3.9) && clock.getDay() == 0, "3.9 s are not enough for a day at 1x (FR-36)");
        check(clock.update(0.2) && clock.getDay() == 1, "a day passes after 4 s at 1x (Table 3-3)");

        clock.setSpeed(SimulationSpeed.X2);
        check(clock.getDay() == 1, "changing the speed does not change the day");
        check(!clock.update(1.0), "the day in progress keeps its length (FR-37)");
        boolean dayPassed = false;
        for (int i = 0; i < 10 && !dayPassed; i++) {
            dayPassed = clock.update(1.0);
        }
        check(dayPassed && clock.getDay() == 2, "the next day takes 2 s at 2x (FR-37)");
        clock.setSpeed(SimulationSpeed.X4);
        clock.update(5.0); // finishes the day in progress
        int day = clock.getDay();
        check(clock.update(1.0) && clock.getDay() == day + 1, "a day takes 1 s at 4x");
        clock.setSpeed(SimulationSpeed.X8);
        clock.update(1.0); // finishes the day in progress
        day = clock.getDay();
        check(clock.update(0.5) && clock.getDay() == day + 1, "a day takes 0.5 s at 8x");
    }

    static void testClockIgnoresBadTimeValues() {
        SimulationClock clock = backyard().getClock();
        clock.resume();
        check(!clock.update(-5) && !clock.update(0) && !clock.update(Double.NaN) && !clock.update(Double.POSITIVE_INFINITY),
            "negative, zero, NaN and infinite times are ignored (NFR-4)");
        check(clock.getDay() == 0, "no day passed");
        check(clock.update(1000) && clock.getDay() == 1, "a very long pause gives one day, not a burst of days");
    }

    static void testPauseAndOneDayStep() {
        SimulationClock clock = backyard().getClock();
        clock.resume();
        check(clock.isRunning(), "the clock is RUNNING after resume (FR-38)");
        check(rejected(clock::advanceOneDay), "+1 Day is rejected while RUNNING (FR-39)");
        check(clock.getDay() == 0, "no day passed after the rejection");
        clock.pause();
        check(clock.getState() == SimulationState.PAUSED, "the clock is PAUSED after pause (FR-38)");
        clock.advanceOneDay();
        clock.advanceOneDay();
        check(clock.getDay() == 2, "+1 Day advances exactly one day each time while PAUSED (FR-39)");
    }

    static void testDailyUpdateOrder() {
        Backyard yard = backyard();
        List<String> events = new ArrayList<>();
        yard.getWeatherManager().register(weather -> events.add("weather"));
        yard.getClock().register(day -> events.add("day" + day));
        yard.getClock().advanceOneDay();
        check(events.equals(List.of("weather", "day1")), "the weather is generated before the observers are told (FR-40): " + events);
    }

    static void testResetRestoresTheGarden() {
        Backyard yard = backyard();
        yard.getControlPanel().setWeather(0, 100, 0, 0);
        RaisedBed bed = yard.addBed(3);
        bed.addPlant(Species.RADISH);
        yard.getClock().setSpeed(SimulationSpeed.X4);
        for (int i = 0; i < 5; i++) yard.getClock().advanceOneDay();
        yard.reset();
        check(yard.getClock().getDay() == 0 && yard.getClock().getState() == SimulationState.PAUSED, "reset: day 0 and PAUSED (FR-41)");
        check(yard.getBedCount() == 1 && bed.getCapacity() == 3, "reset keeps the beds and their capacity (FR-41)");
        check(bed.getPlantCount() == 0, "reset removes the plants (FR-41)");
        check(near(bed.getSoil().getMoisture(), Config.INITIAL_SOIL_MOISTURE), "reset restores the soil (FR-41)");
        check(yard.getClock().getSpeed() == SimulationSpeed.X4, "reset keeps the selected speed");
        check(near(yard.getControlPanel().getPercentage(WeatherType.CLOUDY), 100), "reset keeps the weather settings");
    }

    static void testCreateNewBackyard() {
        Backyard yard = backyard();
        yard.getControlPanel().setWeather(20, 30, 50, 2);
        yard.addBed(3).addPlant(Species.CARROT);
        yard.getClock().setSpeed(SimulationSpeed.X4);
        yard.getClock().advanceOneDay();
        yard.createNewBackyard();
        check(yard.getBeds().isEmpty() && yard.getHarvestHistory().isEmpty(), "a new backyard has no beds and no history (FR-1)");
        check(yard.getClock().getDay() == 0 && !yard.getClock().isRunning()
                && yard.getClock().getSpeed() == SimulationSpeed.X1, "a new backyard starts at day 0, paused, at 1x (FR-1)");
        check(near(yard.getControlPanel().getPercentage(WeatherType.SUNNY), 40)
                && near(yard.getControlPanel().getTemperatureOffset(), 0), "a new backyard has the default weather settings (FR-1)");
    }

    static void testSnapshotRestore() {
        Backyard yard = backyard();
        yard.getControlPanel().setWeather(20, 30, 50, 2);
        RaisedBed removed = yard.addBed(2);
        RaisedBed bed = yard.addBed(4);
        yard.removeBed(removed);
        bed.getSoil().water();
        bed.getSoil().fertilize();
        Plant cucumber = bed.addPlant(Species.CUCUMBER, 2);
        cucumber.addPest(PestType.APHID.create());
        yard.addHarvestRecord(new HarvestRecord("Carrot", Category.ROOT, 0.05, 0.04, 1));
        yard.getClock().setSpeed(SimulationSpeed.X2);
        yard.getClock().advanceOneDay();
        yard.getClock().resume();
        yard.getClock().update(0.5);
        yard.getClock().pause();

        Gson gson = new Gson();
        GameState serializedState = gson.fromJson(gson.toJson(yard.snapshot()), GameState.class);
        serializedState.validate();
        Backyard restored = Backyard.restore(serializedState);
        RaisedBed restoredBed = restored.getBed(2);
        Plant restoredCucumber = restoredBed.getPlantAt(2);

        check(restored.getBed(1) == null && restoredBed.getCapacity() == 4,
            "snapshot restore preserves bed IDs, gaps and capacities");
        check(near(restoredBed.getSoil().getMoisture(), bed.getSoil().getMoisture())
                && near(restoredBed.getSoil().getQuality(), bed.getSoil().getQuality()),
            "snapshot restore preserves soil values");
        check(restoredCucumber.getSpecies() == Species.CUCUMBER
                && restoredCucumber.getAge() == cucumber.getAge()
                && near(restoredCucumber.getHealth(), cucumber.getHealth())
                && restoredCucumber.getPests().size() == 1
                && near(restoredCucumber.getPests().get(0).getSeverity(), cucumber.getPests().get(0).getSeverity()),
            "snapshot restore preserves plant stage and pest state");
        check(restored.getClock().getDay() == yard.getClock().getDay()
                && !restored.getClock().isRunning()
                && near(restored.getClock().getElapsedInCurrentDay(), 0.5)
                && restored.getClock().getCurrentWeather().equals(yard.getClock().getCurrentWeather()),
            "snapshot restore preserves clock progress and current weather while paused");
        check(near(restored.getTotalYieldKg(), yard.getTotalYieldKg())
                && restored.getHarvestHistory().size() == 1
                && near(restored.getControlPanel().getTemperatureOffset(), 2),
            "snapshot restore preserves harvest history, total yield and weather settings");
    }

    // ------------------------------------------------------------------
    // Control panel and tools (FR-18 to FR-21, FR-26, FR-27, FR-42 to FR-44)
    // ------------------------------------------------------------------

    static void testFiveToolsAndSelection() {
        ControlPanel panel = backyard().getControlPanel();
        List<String> names = new ArrayList<>();
        for (GardenTool tool : panel.getTools()) {
            names.add(tool.getName());
        }
        check(names.equals(List.of("Watering Can", "Fertilizer", "Soil Tiller", "Pest Control", "Harvesting")),
            "the five tools of FR-42: " + names);
        check(panel.getSelectedTool() == null, "no tool is selected at the start");
        panel.selectTool(panel.getTool(WateringCan.class));
        check(panel.getSelectedTool() instanceof WateringCan, "a tool can be selected (FR-43)");
        panel.selectTool(null);
        check(panel.getSelectedTool() == null, "the selection can be cleared (Navigate)");
    }

    static void testNoToolSelected() {
        Backyard yard = backyard();
        RaisedBed bed = yard.addBed(2);
        check(rejected(() -> yard.getControlPanel().applySelectedTool(bed)), "using no tool is rejected (FR-44)");
    }

    static void testSoilTools() {
        Backyard yard = backyard();
        ControlPanel panel = yard.getControlPanel();
        RaisedBed bed = yard.addBed(2);
        SoilModule soil = bed.getSoil();

        panel.selectTool(panel.getTool(WateringCan.class));
        String message = panel.applySelectedTool(bed);
        check(near(soil.getMoisture(), 0.80), "watering adds 0.30 moisture (FR-18)");
        check(message != null && message.contains("Bed 1"), "the tool returns a message for the status bar");
        panel.applySelectedTool(bed);
        check(near(soil.getMoisture(), 1.0), "moisture does not go above 1 (FR-18)");

        Plant carrot = bed.addPlant(Species.CARROT);
        String plantMessage = panel.applySelectedTool(bed, carrot);
        check(plantMessage.contains("Watered Bed 1 (1 plant). Soil moisture is now"),
            "watering a plant reports the whole bed, because the whole bed is watered");
        bed.removePlant(carrot);

        panel.selectTool(panel.getTool(FertilizerTool.class));
        Plant cabbage = bed.addPlant(Species.CABBAGE);
        String fertilizerMessage = panel.applySelectedTool(bed, cabbage);
        check(fertilizerMessage.contains("Cabbage's bed (Bed 1) was fertilized"),
            "fertilizing a selected plant identifies the plant and its bed");
        bed.removePlant(cabbage);
        check(near(soil.getQuality(), 0.60), "fertilizer adds 0.10 quality (FR-19)");

        panel.selectTool(panel.getTool(SoilTiller.class));
        panel.applySelectedTool(bed);
        check(near(soil.getQuality(), 0.85), "the tiller adds 0.25 quality (FR-20)");
        panel.applySelectedTool(bed);
        check(near(soil.getQuality(), 1.0), "soil quality does not go above 1 (FR-20)");
    }

    static void testTillerNeedsAnEmptyBed() {
        Backyard yard = backyard();
        ControlPanel panel = yard.getControlPanel();
        RaisedBed bed = yard.addBed(2);
        bed.addPlant(Species.LETTUCE);
        double before = bed.getSoil().getQuality();
        panel.selectTool(panel.getTool(SoilTiller.class));
        check(rejected(() -> panel.applySelectedTool(bed)), "the tiller is rejected in a bed with a plant (FR-21)");
        check(near(bed.getSoil().getQuality(), before), "the soil is unchanged after the rejection (FR-21)");
    }

    static void testPestControlWithoutPests() {
        Backyard yard = backyard();
        ControlPanel panel = yard.getControlPanel();
        RaisedBed bed = yard.addBed(2);
        Plant cabbage = bed.addPlant(Species.CABBAGE);
        panel.selectTool(panel.getTool(PestControlTool.class));
        check(rejected(() -> panel.applySelectedTool(bed)), "pest control without pests is rejected (FR-27)");
        cabbage.addPest(PestType.CATERPILLAR.create());
        String message = panel.applySelectedTool(bed, cabbage);
        check(message.contains("Pest control: Cabbage (Bed 1), 1 pest removed; no pests remain."),
            "pest control feedback is concise and identifies the selected plant and bed");
    }

    static void testHarvestRejections() {
        Backyard yard = backyard();
        ControlPanel panel = yard.getControlPanel();
        RaisedBed bed = yard.addBed(2);
        Plant young = bed.addPlant(Species.CARROT);
        panel.selectTool(panel.getTool(HarvestingTool.class));
        check(rejected(() -> panel.applySelectedTool(bed, young)), "harvesting a young plant is rejected (FR-45)");
        check(rejected(() -> panel.applySelectedTool(bed)), "harvesting without a plant is rejected");
        check(bed.getPlantCount() == 1 && yard.getHarvestHistory().isEmpty(), "nothing changed after the rejections (NFR-5)");
        try {
            panel.applySelectedTool(bed, young);
        } catch (GardenException e) {
            check(e.getMessage().contains("days"), "the message says how many days are left (NFR-2)");
        }
    }

    static void testToolOnRemovedBed() {
        Backyard yard = backyard();
        ControlPanel panel = yard.getControlPanel();
        RaisedBed bed = yard.addBed(2);
        yard.removeBed(bed);
        panel.selectTool(panel.getTool(WateringCan.class));
        check(rejected(() -> panel.applySelectedTool(bed)), "a tool on a removed bed is rejected (NFR-4)");
    }

    public static void main(String[] args) {
        testNewBackyard();
        testAddBedAndSoil();
        testBedCapacityRules();
        testChangeCapacity();
        testFullBed();
        testRemoveBedFreesNumberAndObservers();

        testDefaultWeatherSettings();
        testWeatherSettingsAreScaled();
        testWeatherSettingsValidation();
        testWeatherDistribution();
        testWeatherTypeWithZeroPercentNeverHappens();
        testTemperatureRangesAndStates();
        testTemperatureDamage();
        testHealthProblems();

        testClockRunsAtTheSelectedSpeed();
        testClockIgnoresBadTimeValues();
        testPauseAndOneDayStep();
        testDailyUpdateOrder();
        testResetRestoresTheGarden();
        testCreateNewBackyard();
        testSnapshotRestore();

        testFiveToolsAndSelection();
        testNoToolSelected();
        testSoilTools();
        testTillerNeedsAnEmptyBed();
        testPestControlWithoutPests();
        testHarvestRejections();
        testToolOnRemovedBed();

        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
