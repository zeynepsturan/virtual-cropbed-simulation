package vrscb.model;

import java.util.Random;

/** Carrot (root category). The numbers are in Config. */
public class Carrot extends Plant implements Root {

    public Carrot(SoilReader soil, Random random, PlantListener listener) {
        super(Species.CARROT, soil, random, listener);
    }
}
