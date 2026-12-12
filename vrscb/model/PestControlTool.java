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
        String target = plant == null ? bed.getName() : plant.getName() + " (" + bed.getName() + ")";
        String message = "Pest control: " + target + ", " + removed
                + (removed == 1 ? " pest removed" : " pests removed");
        return remaining == 0
                ? message + "; no pests remain."
                : message + "; " + remaining + (remaining == 1 ? " pest remains." : " pests remain.");
    }

    private static int countPests(RaisedBed bed) {
        int count = 0;
        for (Plant p : bed.getPlants()) {
            count += p.getPests().size();
        }
        return count;
    }
}
