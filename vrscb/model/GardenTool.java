package vrscb.model;

/**
 * Common abstraction of the gardening tools (FR-42, Figure 3-11). The ControlPanel only knows
 * this interface; what happens depends on the concrete tool (polymorphism). A new tool is added
 * by writing one new class and adding it with {@link ControlPanel#addTool(GardenTool)}, without
 * changing the classes that use tools (NFR-11).
 *
 * The five tools of the system: {@link WateringCan}, {@link FertilizerTool}, {@link SoilTiller},
 * {@link PestControlTool} and {@link HarvestingTool}.
 */
public interface GardenTool {

    /** Name shown in the GUI, for example "Watering Can". */
    String getName();

    /**
     * True if the tool acts on one plant (HarvestingTool); false if it acts on a whole bed.
     * The GUI can use this to decide whether the Gardener has to click a plant or a bed.
     */
    default boolean needsPlant() {
        return false;
    }

    /**
     * Applies the tool (FR-43).
     *
     * @param bed   the target bed (never null)
     * @param plant the selected plant in that bed, or null if the Gardener selected the bed itself;
     *              tools that act on a whole bed ignore it
     * @return a short message for the Gardener that describes what happened
     * @throws GardenException or PlantException if the operation is not possible; the message
     *                         explains why and nothing is changed (FR-53, NFR-5)
     */
    String use(RaisedBed bed, Plant plant);
}
