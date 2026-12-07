package vrscb.model;

import java.util.Random;

/** Pea (legume category). The numbers are in Config. */
public class Pea extends Plant implements Legume {

    public Pea(SoilReader soil, Random random, PlantListener listener) {
        super(Species.PEA, soil, random, listener);
    }
}
