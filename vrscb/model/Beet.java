package vrscb.model;

import java.util.Random;

/** Beet (root category). The numbers are in Config. */
public class Beet extends Plant implements Root {

    public Beet(SoilReader soil, Random random, PlantListener listener) {
        super(Species.BEET, soil, random, listener);
    }
}
