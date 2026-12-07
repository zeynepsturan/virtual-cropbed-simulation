package vrscb.model;

import java.util.Random;

/** Mint (herb category). The numbers are in Config. */
public class Mint extends Plant implements Herb {

    public Mint(SoilReader soil, Random random, PlantListener listener) {
        super(Species.MINT, soil, random, listener);
    }
}
