package vrscb.model;

import java.util.Random;

/** Cauliflower (brassica category). The numbers are in Config. */
public class Cauliflower extends Plant implements Brassica {

    public Cauliflower(SoilReader soil, Random random, PlantListener listener) {
        super(Species.CAULIFLOWER, soil, random, listener);
    }
}
