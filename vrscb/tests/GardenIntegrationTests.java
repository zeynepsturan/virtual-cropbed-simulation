package vrscb.tests;

import vrscb.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tests of the plant and pest model together with the garden (Backyard, RaisedBed, SoilModule,
 * SimulationClock, WeatherManager and the gardening tools). Plain Java, no JUnit.
 * Run from the repository root:
 *   javac -d out vrscb/model/*.java vrscb/tests/GardenIntegrationTests.java
 *   java -cp out vrscb.tests.GardenIntegrationTests
 */
public class GardenIntegrationTests {

    static int passed = 0, failed = 0;

    /** A Random that never lets a pest appear; the weather settings below make the rest predictable. */
    static class NoPestRandom extends Random {
        @Override public double nextDouble() { return 0.99; }
    }

    static void check(boolean ok, String name) {
        if (ok) { passed++; } else { failed++; System.out.println("FAIL: " + name); }
    }

    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    /** A backyard whose days are all CLOUDY (soil moisture -0.04 a day) and without pests. */
    static Backyard cloudyBackyard() {
        Backyard yard = new Backyard("Test", new NoPestRandom());
        yard.getControlPanel().setWeather(0, 100, 0, 0);
        return yard;
    }

    static void testDayPasses() {
        Backyard yard = cloudyBackyard();
        RaisedBed bed = yard.addBed(3);
        bed.getSoil().till();                 // 0.50 + 0.25: enough for a root crop (need 0.60)
        Plant plant = bed.addPlant(Species.RADISH);
        check(plant.getGrowthStage() == GrowthStage.SEED && plant.getAge() == 0, "new plant is SEED with age 0");
        yard.getClock().advanceOneDay();
        check(plant.getAge() == 1, "plant age 1 after one day");
        check(near(bed.getSoil().getMoisture(), 0.46), "soil moisture 0.46 after a cloudy day");
        check(near(plant.getHydration(), 0.48), "plant hydration uses the updated soil moisture (FR-17)");
        check(plant.getHealth() == 1.0, "health stays 1.0");
        check(near(bed.getSoil().getQuality(), 0.75 - Config.PLANT_DAILY_SOIL_USE),
                "the living plant used soil quality during the day");
    }

    static void testHarvestWithTool() {
        Backyard yard = cloudyBackyard();
        RaisedBed bed = yard.addBed(3);
        Plant plant = bed.addPlant(Species.RADISH);
        WateringCan can = yard.getControlPanel().getTool(WateringCan.class);
        for (int day = 1; day <= 25; day++) {
            if (bed.getSoil().getMoisture() < 0.5) can.use(bed, null);
            yard.getClock().advanceOneDay();
        }
        check(plant.getGrowthStage() == GrowthStage.MATURE, "radish MATURE on day 25");
        double health = plant.getHealth();
        double quality = bed.getSoil().getQuality();
        HarvestingTool tool = yard.getControlPanel().getTool(HarvestingTool.class);
        String message = tool.use(bed, plant);
        check(message.contains("Harvested"), "harvest message: " + message);
        check(yard.getHarvestHistory().size() == 1, "one harvest record");
        check(near(yard.getHarvestHistory().get(0).yieldKg(), 0.05 * health), "yield = expected yield x health");
        check(yard.getHarvestHistory().get(0).day() == 25, "harvest day is the current day");
        check(near(bed.getSoil().getQuality(), quality - 0.05), "soil quality -0.05 after harvest (FR-46)");
        check(bed.getPlantCount() == 0, "single-harvest plant removed from the bed (FR-47)");
        check(near(yard.getTotalYieldKg(), 0.05 * health), "total yield");
    }

    static void testRejectedHarvestChangesNothing() {
        Backyard yard = cloudyBackyard();
        RaisedBed bed = yard.addBed(3);
        Plant plant = bed.addPlant(Species.TOMATO);
        yard.getClock().advanceOneDay();
        double quality = bed.getSoil().getQuality();
        int age = plant.getAge();
        boolean threw = false;
        try {
            yard.getControlPanel().getTool(HarvestingTool.class).use(bed, plant);
        } catch (RuntimeException e) {
            threw = e.getMessage().contains("not ready for harvest");
        }
        check(threw, "immature harvest is rejected with a message");
        check(yard.getHarvestHistory().isEmpty() && near(bed.getSoil().getQuality(), quality)
                && plant.getAge() == age && bed.getPlantCount() == 1, "rejected harvest changes nothing (NFR-5)");
    }

    static void testDeathIsReported() {
        Backyard yard = cloudyBackyard();
        List<Plant> died = new ArrayList<>();
        yard.setPlantListener(died::add);
        RaisedBed bed = yard.addBed(2);
        Plant plant = bed.addPlant(Species.LETTUCE);       // never watered: the soil dries out
        int day = 0;
        while (!plant.isDead() && day < 200) {
            yard.getClock().advanceOneDay();
            day++;
        }
        check(plant.isDead() && plant.getGrowthStage() == GrowthStage.DEAD, "unwatered plant dies");
        check(died.size() == 1 && died.get(0) == plant, "the listener is told once (FR-15)");
        check(bed.getPlantCount() == 1, "a DEAD plant keeps its place in the bed (FR-16)");
        int age = plant.getAge();
        for (int i = 0; i < 5; i++) yard.getClock().advanceOneDay();
        check(plant.getAge() == age && died.size() == 1, "a DEAD plant does not change");
        boolean threw = false;
        try {
            yard.getControlPanel().getTool(HarvestingTool.class).use(bed, plant);
        } catch (RuntimeException e) {
            threw = e.getMessage().contains("dead");
        }
        check(threw, "harvesting a DEAD plant gives a 'dead' message (FR-45)");
        check(bed.removePlant(plant) && bed.getPlantCount() == 0, "a DEAD plant can be removed (FR-10)");
    }

    static void testPestControlTool() {
        Backyard yard = cloudyBackyard();
        RaisedBed bed = yard.addBed(2);
        Plant plant = bed.addPlant(Species.TOMATO);
        PestControlTool tool = yard.getControlPanel().getTool(PestControlTool.class);
        boolean threw = false;
        try { tool.use(bed, null); } catch (GardenException e) { threw = e.getMessage().contains("no pests"); }
        check(threw, "no pests to treat (FR-27)");
        plant.addPest(new Aphid());
        check(bed.hasPests(), "bed has pests");
        String message = tool.use(bed, null);
        check(message.contains("no pests remain") && !bed.hasPests(), "one treatment removes a new pest (FR-26): " + message);
    }

    static void testRemoveBedAndReset() {
        Backyard yard = cloudyBackyard();
        RaisedBed bed = yard.addBed(3);
        bed.addPlant(Species.TOMATO);
        bed.addPlant(Species.CARROT);
        int observers = yard.getClock().getObserverCount();
        check(observers == 3, "soil + 2 plants are time observers: " + observers);
        yard.removeBed(bed);
        check(yard.getClock().getObserverCount() == 0 && yard.getWeatherManager().getObserverCount() == 0,
                "removing a bed unregisters its soil and plants (FR-6)");

        RaisedBed bed2 = yard.addBed(2);
        Plant plant = bed2.addPlant(Species.RADISH);
        for (int i = 0; i < 3; i++) yard.getClock().advanceOneDay();
        bed2.getSoil().water();
        yard.reset();
        check(yard.getClock().getDay() == 0 && yard.getClock().getState() == SimulationState.PAUSED, "reset: day 0, PAUSED");
        check(bed2.getPlantCount() == 0 && yard.getBedCount() == 1, "reset: plants removed, beds kept (FR-41)");
        check(near(bed2.getSoil().getMoisture(), 0.5) && near(bed2.getSoil().getQuality(), Config.INITIAL_SOIL_QUALITY), "reset: initial soil values");
        yard.getClock().advanceOneDay();
        check(plant.getAge() == 3, "a removed plant is no longer updated");
    }

    static void testPlantsUseTheSoil() {
        Backyard yard = cloudyBackyard();
        RaisedBed bed = yard.addBed(4);
        check(near(bed.getSoil().getQuality(), 0.50), "a new bed starts with soil quality 0.50 (Table 3-3)");
        yard.getClock().advanceOneDay();
        check(near(bed.getSoil().getQuality(), 0.50), "an empty bed keeps its soil quality");

        bed.getSoil().till();
        bed.addPlant(Species.TOMATO);
        bed.addPlant(Species.PEPPER);
        bed.addPlant(Species.BEAN);
        yard.getClock().advanceOneDay();
        check(near(bed.getSoil().getQuality(), 0.75 - 3 * Config.PLANT_DAILY_SOIL_USE),
                "every living plant uses 0.003 soil quality per day");

        RaisedBed poor = yard.addBed(1);
        Plant pepper = poor.addPlant(Species.PEPPER);
        yard.getClock().advanceOneDay();
        check(pepper.isSoilInsufficient() && pepper.getHealth() < 1.0,
                "a fruiting plant in a new bed that was not tilled is in unsuitable soil and loses health (FR-22)");

        // Without water the pepper dries out and dies; after that it does not use the soil any more.
        for (int day = 0; day < 300 && !pepper.isDead(); day++) {
            yard.getClock().advanceOneDay();
        }
        check(pepper.isDead(), "the pepper died without water");
        double before = poor.getSoil().getQuality();
        yard.getClock().advanceOneDay();
        check(near(poor.getSoil().getQuality(), before), "a DEAD plant does not use the soil");
    }

    static void testRaisedBedDrains() {
        Backyard yard = new Backyard("Rain", new NoPestRandom());
        yard.getControlPanel().setWeather(0, 0, 100, 0);
        RaisedBed bed = yard.addBed(2);
        bed.getSoil().till();
        Plant lettuce = bed.addPlant(Species.LETTUCE);
        boolean waterlogged = false;
        for (int day = 0; day < 30; day++) {
            yard.getClock().advanceOneDay();
            waterlogged |= lettuce.getHydration() > Config.HYDRATION_WATERLOGGED_LIMIT;
        }
        check(near(bed.getSoil().getMoisture(), 0.90), "after many rainy days the bed drains to 0.90: "
                + bed.getSoil().getMoisture());
        check(!waterlogged && near(lettuce.getHealth(), 1.0), "a month of rain does not drown a plant in a raised bed");

        RaisedBed wet = yard.addBed(1);
        wet.getSoil().till();
        Plant basil = wet.addPlant(Species.BASIL);
        ControlPanel panel = yard.getControlPanel();
        panel.selectTool(panel.getTool(WateringCan.class));
        for (int day = 0; day < 10; day++) {
            panel.applySelectedTool(wet);
            panel.applySelectedTool(wet);
            yard.getClock().advanceOneDay();
        }
        check(basil.getHydration() > Config.HYDRATION_WATERLOGGED_LIMIT && basil.getHealth() < 1.0,
                "too much watering by the Gardener still makes a plant waterlogged");
    }

    static void testThousandDays() {
        Backyard yard = new Backyard("Long", new Random(42));
        for (int i = 0; i < 10; i++) {
            RaisedBed bed = yard.addBed(10);
            for (int j = 0; j < 10; j++) bed.addPlant(Species.values()[(i * 10 + j) % Species.values().length]);
        }
        boolean inRange = true;
        long slowest = 0;
        for (int day = 1; day <= 1000; day++) {
            long start = System.nanoTime();
            yard.getClock().advanceOneDay();
            slowest = Math.max(slowest, System.nanoTime() - start);
            for (RaisedBed bed : yard.getBeds()) {
                inRange &= between(bed.getSoil().getMoisture()) && between(bed.getSoil().getQuality());
                for (Plant plant : bed.getPlants()) {
                    inRange &= between(plant.getHealth()) && between(plant.getHydration());
                    for (Pest pest : plant.getPests()) inRange &= between(pest.getSeverity());
                }
            }
        }
        check(inRange, "all values stay between 0 and 1 for 1000 days (NFR-6)");
        check(slowest / 1_000_000.0 < 100.0, "the daily update of 100 plants takes less than 100 ms (NFR-7), slowest: "
                + slowest / 1_000_000.0 + " ms");
    }

    static boolean between(double value) {
        return value >= 0.0 && value <= 1.0;
    }

    public static void main(String[] args) {
        testDayPasses();
        testHarvestWithTool();
        testRejectedHarvestChangesNothing();
        testDeathIsReported();
        testPestControlTool();
        testRemoveBedAndReset();
        testPlantsUseTheSoil();
        testRaisedBedDrains();
        testThousandDays();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
