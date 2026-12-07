package vrscb.model;

import java.util.Random;

/** Parsley (herb category). The numbers are in Config. */
public class Parsley extends Plant implements Herb {

    public Parsley(SoilReader soil, Random random, PlantListener listener) {
        super(Species.PARSLEY, soil, random, listener);
    }
}
