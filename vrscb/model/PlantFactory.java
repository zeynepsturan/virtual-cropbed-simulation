package vrscb.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/** Creates a plant from a Species (used by the "Add Plant" dialog and the wiki). */
public final class PlantFactory {

    /** Creates one plant; the constructor of each species class has the same shape. */
    @FunctionalInterface
    private interface Creator {
        Plant create(SoilReader soil, Random random, PlantListener listener);
    }

    private static final Map<Species, Creator> CREATORS = new EnumMap<>(Species.class);

    static {
        CREATORS.put(Species.TOMATO, Tomato::new);
        CREATORS.put(Species.PEPPER, Pepper::new);
        CREATORS.put(Species.CUCUMBER, Cucumber::new);
        CREATORS.put(Species.LETTUCE, Lettuce::new);
        CREATORS.put(Species.SPINACH, Spinach::new);
        CREATORS.put(Species.ARUGULA, Arugula::new);
        CREATORS.put(Species.CARROT, Carrot::new);
        CREATORS.put(Species.RADISH, Radish::new);
        CREATORS.put(Species.BEET, Beet::new);
        CREATORS.put(Species.BEAN, Bean::new);
        CREATORS.put(Species.PEA, Pea::new);
        CREATORS.put(Species.BASIL, Basil::new);
        CREATORS.put(Species.MINT, Mint::new);
        CREATORS.put(Species.PARSLEY, Parsley::new);
        CREATORS.put(Species.BROCCOLI, Broccoli::new);
        CREATORS.put(Species.CAULIFLOWER, Cauliflower::new);
        CREATORS.put(Species.CABBAGE, Cabbage::new);
    }

    private PlantFactory() {
    }

    public static Plant create(Species species, SoilReader soil, Random random, PlantListener listener) {
        return CREATORS.get(species).create(soil, random, listener);
    }

    /** Same as above, but the species is found by its display name ("Tomato"). Returns null if unknown. */
    public static Plant create(String name, SoilReader soil, Random random, PlantListener listener) {
        for (Species species : Species.values()) {
            if (species.getDisplayName().equalsIgnoreCase(name)) {
                return create(species, soil, random, listener);
            }
        }
        return null;
    }
}
