package vrscb.model;

/**
 * FertilizerTool (FR-19, UC-07): increases the quality of the bed's soil by 0.10 (Table 3-3).
 * The quality does not go above 1.
 */
public class FertilizerTool implements GardenTool {

    @Override
    public String getName() {
        return "Fertilizer";
    }

    @Override
    public String use(RaisedBed bed, Plant plant) {
        bed.getSoil().fertilize();
        String target = plant == null
                ? "Fertilized " + bed.getName() + "."
                : plant.getName() + "'s bed (" + bed.getName() + ") was fertilized.";
        return target + " Soil quality is now "
                + Percent.of(bed.getSoil().getQuality()) + ".";
    }
}
