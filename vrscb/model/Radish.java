package vrscb.model;

import java.util.Random;

/** Radish (root category). The numbers are in Config. */
public class Radish extends Plant implements Root {

    public Radish(SoilReader soil, Random random, PlantListener listener) {
        super(Species.RADISH, soil, random, listener);
    }
}
