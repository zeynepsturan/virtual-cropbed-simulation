package vrscb.model;

import java.util.Random;

/** Cucumber (fruiting category). The numbers are in Config. */
public class Cucumber extends Plant implements Fruiting {

    public Cucumber(SoilReader soil, Random random, PlantListener listener) {
        super(Species.CUCUMBER, soil, random, listener);
    }
}
