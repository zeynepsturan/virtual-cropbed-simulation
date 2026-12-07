package vrscb.model;

import java.util.Random;

/** Tomato (fruiting category). The numbers are in Config. */
public class Tomato extends Plant implements Fruiting {

    public Tomato(SoilReader soil, Random random, PlantListener listener) {
        super(Species.TOMATO, soil, random, listener);
    }
}
