package vrscb.model;

/**
 * PestControlTool (FR-26, FR-27, UC-08): reduces the severity of every pest on the plants of the
 * bed by 0.50 (Table 3-3) and removes each pest whose severity reaches 0. If the bed has no
 * pests, the Gardener is told so and nothing changes.
 */
public class PestControlTool implements GardenTool {

    @Override
    public String getName() {
        return "Pest Control";
    }

    @Override
    public String use(RaisedBed bed, Plant plant) {
        if (!bed.hasPests()) {
            throw new GardenException("There are no pests to treat in " + bed.getName() + ".");
        }
        int before = countPests(bed);
        for (Plant p : bed.getPlants()) {
            p.treatPests(Config.PEST_CONTROL_REDUCTION);
        }
        int remaining = countPests(bed);
        int removed = before - remaining;
        String target = plant == null
                ? "Treated the pests in " + bed.getName()
                : "Applied pest control to " + bed.getName() + " (selected plant: " + plant.getName() + ")";
        String message = target + ": " + removed
                + (removed == 1 ? " pest" : " pests") + " removed";
        return remaining == 0
                ? message + ", no pests left."
                : message + ", " + remaining + " still active. Treat again to remove "
                        + (remaining == 1 ? "it." : "them.");
    }

    private static int countPests(RaisedBed bed) {
        int count = 0;
        for (Plant p : bed.getPlants()) {
            count += p.getPests().size();
        }
        return count;
    }
}
