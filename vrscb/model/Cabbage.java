package vrscb.model;

import java.util.Random;

/** Cabbage (brassica category). The numbers are in Config. */
public class Cabbage extends Plant implements Brassica {

    public Cabbage(SoilReader soil, Random random, PlantListener listener) {
        super(Species.CABBAGE, soil, random, listener);
    }
}
