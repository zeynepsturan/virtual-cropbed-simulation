package vrscb.views;

import javafx.scene.image.Image;
import vrscb.model.Plant;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Finds the picture of a plant for its growth stage (FR-15). Pictures are loaded once. */
final class PlantImages {

    private static final Map<String, Image> CACHE = new HashMap<>();

    private PlantImages() {
    }

    /** The picture for the plant's current stage: a dead plant has its own picture. */
    static Image of(Plant plant) {
        String name = plant.getSpecies().getDisplayName().toLowerCase();
        switch (plant.getGrowthStage()) {
            case DEAD:
                return load(name + "_dead");
            case SEED:
                return stageImage(name, 0);
            case SEEDLING:
                return stageImage(name, 1);
            case VEGETATIVE:
            case HARVESTED: // a harvested plant grows again, so it looks like a young plant
                return stageImage(name, 2);
            case FLOWERING:
                return stageImage(name, 3);
            default: // MATURE
                return stageImage(name, 4);
        }
    }

    /** Some species have no picture for every stage, so the next lower stage is used then. */
    private static Image stageImage(String name, int stage) {
        for (int s = stage; s >= 0; s--) {
            String suffix = s == 0 ? "_0_seed" : s == 1 ? "_1_seedling" : s == 2 ? "_2_vegetative"
                : s == 3 ? "_3_flowering" : "_4_fruiting";
            Image image = load(name + suffix);
            if (image != null) {
                return image;
            }
        }
        return null;
    }

    private static Image load(String fileName) {
        if (CACHE.containsKey(fileName)) {
            return CACHE.get(fileName);
        }
        File file = AppAsset.resolve("assets/" + fileName + ".png");
        Image image = file.isFile() ? new Image(file.toURI().toString()) : null;
        CACHE.put(fileName, image);
        return image;
    }
}
