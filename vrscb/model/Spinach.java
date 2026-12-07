package vrscb.model;

import java.util.Random;

/** Spinach (leafy category). The numbers are in Config. */
public class Spinach extends Plant implements Leafy {

    public Spinach(SoilReader soil, Random random, PlantListener listener) {
        super(Species.SPINACH, soil, random, listener);
    }
}
