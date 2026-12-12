package vrscb.tests;

import vrscb.model.*;

import java.util.Random;

/**
 * Tests of the plant and pest model (Person A), plain Java, no JUnit.
 * Run from the repository root:
 *   javac -d out vrscb/model/*.java vrscb/tests/PlantTests.java
 *   java -cp out vrscb.tests.PlantTests
 */
public class PlantTests {

    static int passed = 0, failed = 0;

    static class FakeSoil implements SoilReader {
        double moisture = 0.5, quality = 0.7;
        public double getMoisture() { return moisture; }
        public double getQuality() { return quality; }
    }

    static class DeathListener implements PlantListener {
        int count = 0;
        Plant last;
        public void onPlantDied(Plant plant) { count++; last = plant; }
    }

    /** Random that never makes a pest appear (nextDouble always 0.99). */
    static class NoPestRandom extends Random {
        @Override public double nextDouble() { return 0.99; }
    }

    /** Random that always makes a pest appear. */
    static class AlwaysPestRandom extends Random {
        @Override public double nextDouble() { return 0.0; }
    }

    /** A weather with the wanted TemperatureState (the state comes from the temperature, FR-32). */
    static Weather weather(TemperatureState state) {
        switch (state) {
            case HEAT_WAVE: return new Weather(WeatherType.SUNNY, Config.HEAT_WAVE_THRESHOLD + 1);
            case COLD_SNAP: return new Weather(WeatherType.RAINY, Config.COLD_SNAP_THRESHOLD - 1);
            default:        return new Weather(WeatherType.CLOUDY, 20);
        }
    }

    static void check(boolean ok, String name) {
        if (ok) { passed++; } else { failed++; System.out.println("FAIL: " + name); }
    }

    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    static void days(Plant p, int n, int startDay) {
        for (int i = 0; i < n; i++) p.dayPassed(startDay + i);
    }

    /** Soil that keeps the plant happy (moisture 0.5, quality 0.9). */
    static FakeSoil goodSoil() {
        FakeSoil s = new FakeSoil();
        s.quality = 0.9;
        return s;
    }

    static Plant make(Species s, SoilReader soil) {
        return PlantFactory.create(s, soil, new NoPestRandom(), null);
    }

    // ------------------------------------------------------------------

    static void testStageBoundaries() {
        for (Species sp : Species.values()) {
            Config.SpeciesData d = Config.species(sp);
            Plant p = make(sp, goodSoil());
            check(p.getGrowthStage() == GrowthStage.SEED, sp + " starts as SEED");
            for (int day = 1; day <= d.matureFrom(); day++) {
                p.dayPassed(day);
                GrowthStage expected;
                if (day <= d.seedEnd()) expected = GrowthStage.SEED;
                else if (day <= d.seedlingEnd()) expected = GrowthStage.SEEDLING;
                else if (day <= d.vegetativeEnd()) expected = GrowthStage.VEGETATIVE;
                else if (d.hasFlowering() && day <= d.floweringEnd()) expected = GrowthStage.FLOWERING;
                else expected = GrowthStage.MATURE;
                check(p.getGrowthStage() == expected, sp + " day " + day + " expected " + expected
                        + " but " + p.getGrowthStage());
            }
            check(p.getGrowthStage() == GrowthStage.MATURE, sp + " MATURE on day " + d.matureFrom());
            check(p.getAge() == d.matureFrom(), sp + " age");
        }
    }

    static void testFactoryAndCategories() {
        for (Species sp : Species.values()) {
            Plant p = make(sp, goodSoil());
            check(p.getSpecies() == sp, "factory species " + sp);
            check(p.getCategory() == Config.species(sp).category(), "category of " + sp);
            check(PlantFactory.create(sp.getDisplayName(), goodSoil(), new Random(1), null) != null,
                    "factory by name " + sp);
        }
        check(PlantFactory.create("Banana", goodSoil(), new Random(1), null) == null, "unknown name");
        boolean threw = false;
        try { PlantFactory.create((Species) null, goodSoil(), new Random(1), null); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "factory rejects null species");
        check(make(Species.TOMATO, goodSoil()) instanceof Fruiting, "Tomato is Fruiting");
        check(make(Species.CABBAGE, goodSoil()) instanceof Brassica, "Cabbage is Brassica");
        check(make(Species.TOMATO, goodSoil()).getRemainingHarvests() == 4, "tomato 4 harvests");
        check(make(Species.CARROT, goodSoil()).getRemainingHarvests() == 1, "carrot 1 harvest");
        check(make(Species.LETTUCE, goodSoil()).getRemainingHarvests() == 3, "lettuce 3 harvests");
    }

    static void testHydrationAndHealth() {
        FakeSoil soil = goodSoil();
        Plant p = make(Species.RADISH, soil);
        p.dayPassed(1);
        check(near(p.getHydration(), 0.5), "hydration average 0.5");
        soil.moisture = 0.9;
        p.dayPassed(2);
        check(near(p.getHydration(), 0.7), "hydration follows soil");
        check(near(p.getHealth(), 1.0), "healthy stays 1.0");

        // dry soil
        FakeSoil dry = goodSoil();
        dry.moisture = 0.0;
        Plant d = make(Species.RADISH, dry);
        d.dayPassed(1);   // hydration 0.25 < 0.30 -> -0.05
        check(near(d.getHydration(), 0.25), "dry hydration");
        check(near(d.getHealth(), 0.95), "dry health loss");

        // waterlogged
        FakeSoil wet = goodSoil();
        wet.moisture = 1.0;
        Plant w = make(Species.RADISH, wet);
        w.dayPassed(1);   // 0.75 -> no loss
        w.dayPassed(2);   // 0.875 -> no loss
        w.dayPassed(3);   // 0.9375 > 0.9 -> -0.03
        check(near(w.getHealth(), 0.97), "waterlogged health loss");

        // poor soil
        FakeSoil poor = goodSoil();
        poor.quality = 0.3;
        Plant q = make(Species.RADISH, poor);
        q.dayPassed(1);
        check(q.isSoilInsufficient(), "soil insufficient");
        check(near(q.getHealth(), 0.97), "poor soil health loss");

        // recovery
        poor.quality = 0.9;
        q.dayPassed(2);
        check(near(q.getHealth(), 0.99), "recovery +0.02");
        q.dayPassed(3);
        check(near(q.getHealth(), 1.0), "recovery clamps at 1");

        // watering
        Plant x = make(Species.RADISH, goodSoil());
        x.water();
        check(near(x.getHydration(), 0.7), "water +0.20");
        x.water(); x.water(); x.water();
        check(near(x.getHydration(), 1.0), "hydration clamps at 1");
    }

    static void testDeath() {
        FakeSoil dry = goodSoil();
        dry.moisture = 0.0;
        DeathListener l = new DeathListener();
        Plant p = PlantFactory.create(Species.TOMATO, dry, new NoPestRandom(), l);
        int day = 0;
        while (!p.isDead() && day < 100) { day++; p.dayPassed(day); }
        check(p.isDead(), "dies in dry soil");
        check(p.getGrowthStage() == GrowthStage.DEAD, "stage DEAD");
        check(near(p.getHealth(), 0.0), "health 0");
        check(l.count == 1 && l.last == p, "listener called once");
        check(day == 20, "dies on day 20 (1.0 / 0.05) but was " + day);
        int age = p.getAge();
        days(p, 5, 50);
        check(p.getAge() == age, "dead plant frozen");
        check(l.count == 1, "listener not called again");
        p.water();
        check(near(p.getHydration(), 0.0) || p.getHydration() < 0.3, "dead plant not watered");
        boolean threw = false;
        try { p.harvest(); } catch (PlantException e) { threw = true; check(e.getMessage().contains("dead"), "dead message"); }
        check(threw, "harvest dead throws");
        check(!p.addPest(new Aphid()), "no pest on dead plant");
    }

    static void testHarvestErrors() {
        Plant p = make(Species.RADISH, goodSoil());
        boolean threw = false;
        try { p.harvest(); } catch (PlantException e) { threw = true; check(e.getMessage().contains("25 days"), "not-ready message: " + e.getMessage()); }
        check(threw, "harvest seed throws");
        check(p.getGrowthStage() == GrowthStage.SEED, "unchanged after failed harvest");
        days(p, 24, 1);
        check(p.getDaysUntilMature() == 1, "1 day until mature");
        threw = false;
        try { p.harvest(); } catch (PlantException e) { threw = true; check(e.getMessage().contains("1 day."), "singular day: " + e.getMessage()); }
        check(threw, "harvest day 24 throws");
    }

    static void testSingleHarvest() {
        Plant p = make(Species.CARROT, goodSoil());
        days(p, 70, 1);
        check(p.getGrowthStage() == GrowthStage.MATURE, "carrot mature");
        HarvestResult r = p.harvest();
        check(r.removable(), "carrot removable");
        check(near(r.record().yieldKg(), 0.06), "carrot yield 0.06");
        check(near(r.record().expectedYieldKg(), 0.06), "carrot expected yield 0.06");
        check(r.record().plantName().equals("Carrot"), "record name");
        check(r.record().category() == Category.ROOT, "record category");
        check(r.record().day() == 70, "record day");
        check(p.getGrowthStage() == GrowthStage.HARVESTED, "carrot HARVESTED");
        boolean threw = false;
        try { p.harvest(); } catch (PlantException e) { threw = true; }
        check(threw, "second harvest throws");
        days(p, 3, 71);
        check(p.getAge() == 70, "harvested plant frozen");
    }

    static void testYieldUsesHealth() {
        FakeSoil soil = goodSoil();
        Plant p = make(Species.RADISH, soil);
        days(p, 20, 1);
        soil.quality = 0.3;     // poor soil -> loses 0.03 a day for 5 days
        days(p, 5, 21);
        double h = p.getHealth();
        check(near(h, 0.85), "health 0.85 before harvest but " + h);
        HarvestResult r = p.harvest();
        check(near(r.record().yieldKg(), 0.05 * 0.85), "yield = expected * health");
        check(near(r.record().expectedYieldKg(), 0.05), "expected yield does not depend on health");
    }

    static void testRepeatHarvest() {
        Plant p = make(Species.TOMATO, goodSoil());     // fruiting: 4 harvests, back to FLOWERING, 7 days
        days(p, 70, 1);
        double total = 0;
        int day = 70;
        for (int i = 1; i <= 4; i++) {
            HarvestResult r = p.harvest();
            total += r.record().yieldKg();
            check(near(r.record().yieldKg(), 1.8 / 4), "tomato yield per harvest " + i);
            check(near(r.record().expectedYieldKg(), 1.8 / 4), "tomato expected yield per harvest " + i);
            if (i < 4) {
                check(!r.removable(), "tomato not removable after harvest " + i);
                check(p.getGrowthStage() == GrowthStage.FLOWERING, "back to FLOWERING");
                check(p.isRegrowing(), "regrowing");
                check(p.getRemainingHarvests() == 4 - i, "remaining harvests");
                boolean threw = false;
                try { p.harvest(); } catch (PlantException e) { threw = true; }
                check(threw, "cannot harvest while regrowing");
                days(p, 6, day + 1);
                check(p.getGrowthStage() == GrowthStage.FLOWERING, "still FLOWERING after 6 days");
                p.dayPassed(day + 7);
                check(p.getGrowthStage() == GrowthStage.MATURE, "MATURE after 7 days");
                day += 7;
            } else {
                check(r.removable(), "removable after last harvest");
                check(p.getGrowthStage() == GrowthStage.HARVESTED, "last harvest -> HARVESTED");
            }
        }
        check(near(total, 1.8), "total yield = expected yield");

        // leafy goes back to VEGETATIVE after 10 days, 3 harvests
        Plant l = make(Species.ARUGULA, goodSoil());
        days(l, 30, 1);
        HarvestResult r = l.harvest();
        check(!r.removable() && l.getGrowthStage() == GrowthStage.VEGETATIVE, "arugula back to VEGETATIVE");
        days(l, 10, 31);
        check(l.getGrowthStage() == GrowthStage.MATURE, "arugula mature after 10 days");
    }

    static void testPests() {
        Plant tomato = make(Species.TOMATO, goodSoil());
        check(tomato.addPest(new Aphid()), "aphid on tomato");
        check(!tomato.addPest(new Aphid()), "no second aphid");
        check(!tomato.addPest(new Caterpillar()), "caterpillar not on tomato");
        check(!tomato.addPest(new RootFly()), "rootfly not on tomato");
        check(tomato.getPests().size() == 1 && tomato.hasPests(), "one pest");

        Plant cab = make(Species.CABBAGE, goodSoil());
        check(cab.addPest(new Caterpillar()) && !cab.addPest(new Aphid()), "cabbage only caterpillar");
        Plant basil = make(Species.BASIL, goodSoil());
        check(basil.addPest(new RootFly()) && !basil.addPest(new Aphid()), "basil only rootfly");

        // pest growth and health loss: severity 0.2 -> grows to 0.25 first, loss 0.025
        Plant p = make(Species.BEAN, goodSoil());
        p.addPest(new Aphid());
        p.dayPassed(1);
        check(near(p.getPests().get(0).getSeverity(), 0.25), "pest grows daily");
        check(near(p.getHealth(), 0.975), "pest health loss " + p.getHealth());

        // treatment: 0.25 -> 0 after two treatments of 0.5 total? 0.25-0.5 -> gone
        check(p.treatPests(Config.PEST_CONTROL_REDUCTION), "treat returns true");
        check(!p.hasPests(), "pest removed when severity reaches 0");
        check(!p.treatPests(Config.PEST_CONTROL_REDUCTION), "treat without pests returns false");

        // partial treatment
        Plant q = make(Species.BEAN, goodSoil());
        q.addPest(new Aphid());
        days(q, 10, 1);     // 0.2 + 0.5 = 0.7
        q.treatPests(0.5);
        check(q.hasPests() && near(q.getPests().get(0).getSeverity(), 0.2), "partial treatment");

        // random appearance
        Plant r = PlantFactory.create(Species.LETTUCE, goodSoil(), new AlwaysPestRandom(), null);
        r.dayPassed(1);
        check(r.getPests().size() == 1 && r.getPests().get(0) instanceof Caterpillar, "pest appears with random");
        r.dayPassed(2);
        check(r.getPests().size() == 1, "no duplicate pest of the same type");
        Plant root = PlantFactory.create(Species.CARROT, goodSoil(), new AlwaysPestRandom(), null);
        root.dayPassed(1);
        check(root.getPests().size() == 1 && root.getPests().get(0) instanceof RootFly, "carrot gets rootfly");

        // pest list is read-only
        boolean threw = false;
        try { p.getPests().add(new Aphid()); } catch (UnsupportedOperationException e) { threw = true; }
        check(threw, "pest list unmodifiable");

        // pests removed on harvest of the last yield and on death
        Plant c = make(Species.RADISH, goodSoil());
        days(c, 25, 1);
        c.addPest(new RootFly());
        c.harvest();
        check(!c.hasPests(), "pests cleared on HARVESTED");
    }

    static void testPestFrequency() {
        // about 3% a day per matching pest type: 20 000 days of one carrot-like plant
        Random rng = new Random(42);
        int appearances = 0;
        int trials = 20000;
        for (int i = 0; i < trials; i++) {
            Plant p = PlantFactory.create(Species.TOMATO, goodSoil(), rng, null);
            p.dayPassed(1);
            if (p.hasPests()) appearances++;
        }
        double rate = appearances / (double) trials;
        check(rate > 0.025 && rate < 0.035, "pest probability about 3% but " + rate);
    }

    static void testTemperatureDamage() {
        Plant leafy = make(Species.LETTUCE, goodSoil());
        leafy.weatherChanged(weather(TemperatureState.HEAT_WAVE));
        leafy.dayPassed(1);
        check(near(leafy.getHealth(), 0.95), "heat wave hurts leafy");
        leafy.weatherChanged(weather(TemperatureState.NORMAL));
        leafy.dayPassed(2);
        check(near(leafy.getHealth(), 0.97), "recovers after heat wave");

        Plant fruit = make(Species.TOMATO, goodSoil());
        fruit.weatherChanged(weather(TemperatureState.HEAT_WAVE));
        fruit.dayPassed(1);
        check(near(fruit.getHealth(), 1.0), "heat wave does not hurt fruiting");
        fruit.weatherChanged(weather(TemperatureState.COLD_SNAP));
        fruit.dayPassed(2);
        check(near(fruit.getHealth(), 0.95), "cold snap hurts fruiting");

        Plant root = make(Species.CARROT, goodSoil());
        root.weatherChanged(weather(TemperatureState.COLD_SNAP));
        root.dayPassed(1);
        check(near(root.getHealth(), 1.0), "cold snap does not hurt root");
        check(root.getTemperatureState() == TemperatureState.COLD_SNAP, "state stored");
    }

    static void testCategoryParameters() {
        check(make(Species.TOMATO, goodSoil()).getSoilQualityNeed() == 0.70, "fruiting soil need");
        check(make(Species.TOMATO, goodSoil()).getRegrowthDays() == 7, "fruiting regrowth");
        check(make(Species.BEAN, goodSoil()).getRegrowthDays() == 5, "legume regrowth");
        check(make(Species.BASIL, goodSoil()).getStageAfterHarvest() == GrowthStage.VEGETATIVE, "herb stage after harvest");
        check(!make(Species.BEET, goodSoil()).isRepeatHarvest(), "root single harvest");
        check(!make(Species.CABBAGE, goodSoil()).isRepeatHarvest(), "brassica single harvest");
    }

    public static void main(String[] args) {
        testStageBoundaries();
        testFactoryAndCategories();
        testHydrationAndHealth();
        testDeath();
        testHarvestErrors();
        testSingleHarvest();
        testYieldUsesHealth();
        testRepeatHarvest();
        testPests();
        testPestFrequency();
        testTemperatureDamage();
        testCategoryParameters();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
