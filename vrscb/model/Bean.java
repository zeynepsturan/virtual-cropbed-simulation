package vrscb.model;

import java.util.Random;

/** Bean (legume category). The numbers are in Config. */
public class Bean extends Plant implements Legume {

    public Bean(SoilReader soil, Random random, PlantListener listener) {
        super(Species.BEAN, soil, random, listener);
    }
}
