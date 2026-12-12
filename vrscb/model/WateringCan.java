package vrscb.model;

/**
 * WateringCan (FR-18, UC-06): increases the moisture of the bed's soil by 0.30 and the
 * hydration of every plant in the bed by 0.20 (Table 3-3). Values do not go above 1;
 * DEAD plants do not change (FR-16).
 */
public class WateringCan implements GardenTool {

    @Override
    public String getName() {
        return "Watering Can";
    }

    @Override
    public String use(RaisedBed bed, Plant plant) {
        bed.getSoil().water();
        int watered = 0;
        for (Plant p : bed.getPlants()) {
            if (!p.isDead()) {
                p.water();
                watered++;
            }
        }
        String target = plant != null && !plant.isDead()
                ? plant.getName() + " is watered (" + bed.getName() + "). "
                : "Watered " + bed.getName() + " (" + watered + (watered == 1 ? " plant" : " plants")
                        + "). ";
        return target + "Soil moisture is now " + Percent.of(bed.getSoil().getMoisture()) + ".";
    }
}
