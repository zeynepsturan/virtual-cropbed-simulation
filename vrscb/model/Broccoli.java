package vrscb.model;

import java.util.Random;

/** Broccoli (brassica category). The numbers are in Config. */
public class Broccoli extends Plant implements Brassica {

    public Broccoli(SoilReader soil, Random random, PlantListener listener) {
        super(Species.BROCCOLI, soil, random, listener);
    }
}
