package vrscb.model;

import java.util.Random;

/** Basil (herb category). The numbers are in Config. */
public class Basil extends Plant implements Herb {

    public Basil(SoilReader soil, Random random, PlantListener listener) {
        super(Species.BASIL, soil, random, listener);
    }
}
