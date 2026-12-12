package vrscb.model;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Random;

/**
 * Creates a plant from a Species (used by RaisedBed and the "Add Plant" dialog).
 *
 * The plant class of a species is found by its name: the class of Species.TOMATO is
 * {@code vrscb.model.Tomato}. So a new species only needs a new class (NFR-10), one constant in
 * {@link Species} and one row in {@link Config}; this factory is not changed.
 */
public final class PlantFactory {

    private PlantFactory() {
    }

    /**
     * Creates one plant of the species in the SEED stage.
     *
     * @throws IllegalArgumentException if the species is null
     * @throws IllegalStateException    if the class of the species is missing or has the wrong constructor
     */
    public static Plant create(Species species, SoilReader soil, Random random, PlantListener listener) {
        if (species == null) {
            throw new IllegalArgumentException("species must not be null");
        }
        String className = PlantFactory.class.getPackageName() + "." + species.getDisplayName();
        try {
            Constructor<?> constructor = Class.forName(className)
                    .getConstructor(SoilReader.class, Random.class, PlantListener.class);
            return (Plant) constructor.newInstance(soil, random, listener);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new IllegalStateException("No plant class " + className
                    + " with a constructor (SoilReader, Random, PlantListener) for " + species, e);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Plant " + species + " could not be created", e);
        }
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
