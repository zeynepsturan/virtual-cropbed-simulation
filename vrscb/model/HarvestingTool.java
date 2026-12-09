package vrscb.model;

import java.util.Locale;

/**
 * HarvestingTool (FR-45 to FR-48, UC-10, Figure 3-12): harvests one MATURE plant.
 *
 * 1. Plant.harvest() rejects a DEAD or not yet MATURE plant with a PlantException whose message
 *    states the reason or the days remaining; the plant is not changed (FR-45).
 * 2. The HarvestRecord is added to the harvest history of the backyard (FR-46).
 * 3. The quality of the bed's soil goes down by 0.05 (FR-46, Table 3-3).
 * 4. A single-harvest plant, or a plant after its last harvest, is removed from the bed (FR-47);
 *    otherwise it stays and regrows (FR-48, done by Plant).
 */
public class HarvestingTool implements GardenTool {

    @Override
    public String getName() {
        return "Harvesting";
    }

    @Override
    public boolean needsPlant() {
        return true;
    }

    @Override
    public String use(RaisedBed bed, Plant plant) {
        if (plant == null) {
            throw new GardenException("Select a plant in " + bed.getName() + " to harvest it.");
        }
        if (!bed.contains(plant)) {
            throw new IllegalArgumentException(plant.getName() + " is not in " + bed.getName());
        }

        HarvestResult result = plant.harvest();
        bed.getBackyard().addHarvestRecord(result.record());
        bed.getSoil().depleteAfterHarvest();

        String message = String.format(Locale.ROOT, "Harvested %.2f kg of %s from %s.",
                result.record().yieldKg(), plant.getName(), bed.getName());
        if (result.removable()) {
            bed.removePlant(plant);
            return message + " The plant has been removed from the bed.";
        }
        int left = plant.getRemainingHarvests();
        return message + " It will regrow in " + plant.getDaysUntilMature()
                + (plant.getDaysUntilMature() == 1 ? " day" : " days") + " (" + left
                + (left == 1 ? " harvest" : " harvests") + " left).";
    }
}
