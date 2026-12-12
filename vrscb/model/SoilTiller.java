package vrscb.model;

/**
 * SoilTiller (FR-20, FR-21, UC-09): increases the quality of the bed's soil by 0.25, which is
 * more than fertilizing (Table 3-3), but only in an empty bed. If the bed contains plants
 * (DEAD plants count too) the operation is rejected and the soil is not changed.
 */
public class SoilTiller implements GardenTool {

    @Override
    public String getName() {
        return "Soil Tiller";
    }

    @Override
    public String use(RaisedBed bed, Plant plant) {
        int count = bed.getPlantCount();
        if (count > 0) {
            throw new GardenException(bed.getName() + " still has " + count + (count == 1 ? " plant" : " plants")
                    + ". The soil can only be tilled in an empty bed. Harvest or remove the plants first,"
                    + " or use the Fertilizer instead.");
        }
        bed.getSoil().till();
        return "Tilled the soil of " + bed.getName() + ". Soil quality is now "
                + Percent.of(bed.getSoil().getQuality()) + ".";
    }
}
