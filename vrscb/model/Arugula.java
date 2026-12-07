package vrscb.model;

import java.util.Random;

/** Arugula (leafy category). The numbers are in Config. */
public class Arugula extends Plant implements Leafy {

    public Arugula(SoilReader soil, Random random, PlantListener listener) {
        super(Species.ARUGULA, soil, random, listener);
    }
}
