package vrscb.model;

import java.util.Random;

/** Lettuce (leafy category). The numbers are in Config. */
public class Lettuce extends Plant implements Leafy {

    public Lettuce(SoilReader soil, Random random, PlantListener listener) {
        super(Species.LETTUCE, soil, random, listener);
    }
}
