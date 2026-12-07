package vrscb.model;

/** Called by a plant when something happens that the Gardener must be told about (FR-15). */
public interface PlantListener {
    void onPlantDied(Plant plant);
}
