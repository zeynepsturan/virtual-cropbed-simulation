package vrscb.model;

import java.util.Random;

/** Pepper (fruiting category). The numbers are in Config. */
public class Pepper extends Plant implements Fruiting {

    public Pepper(SoilReader soil, Random random, PlantListener listener) {
        super(Species.PEPPER, soil, random, listener);
    }
}
