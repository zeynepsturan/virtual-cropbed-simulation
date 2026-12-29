package vrscb.views;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import vrscb.model.Config;
import vrscb.model.GrowthStage;
import vrscb.model.Pest;
import vrscb.model.Plant;
import vrscb.model.RaisedBed;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The tooltip of a plant: its values from the model (FR-51). 0-1 values are shown as percentages and
 * values below the limits of Table 3-3 are shown in the warning colour (NFR-3, FR-22).
 */
final class PlantTooltip {

    private static final String NORMAL = "#ffffff";
    private static final String MUTED = AppStyles.MUTED;
    private static final String WARNING = "#ff8a65";
    /** The RAD gives no limit for health, so a plant with less than 30 % health is marked. */
    static final double HEALTH_WARNING = 0.30;

    /** The small pictures are loaded once, because the tooltip is rewritten at every refresh. */
    private static final Map<String, Image> ICONS = new HashMap<>();

    private PlantTooltip() {
    }

    static Tooltip create(Plant plant, RaisedBed bed) {
        Tooltip tooltip = new Tooltip();
        tooltip.setText(null);
        tooltip.setShowDelay(Duration.millis(120));
        tooltip.setHideDelay(Duration.millis(100));
        tooltip.setStyle("-fx-background-color: #262324; -fx-border-color: #3a3638; "
            + "-fx-border-radius: 8px; -fx-background-radius: 8px;");
        update(tooltip, plant, bed);
        return tooltip;
    }

    /** Writes the current values of the plant into an existing tooltip, also while it is shown. */
    static void update(Tooltip tooltip, Plant plant, RaisedBed bed) {
        Label title = new Label(" " + plant.getName());
        title.setStyle("-fx-text-fill: " + AppStyles.LIME + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        Image iconImage = icon(plant.getName());
        if (iconImage != null) {
            ImageView icon = new ImageView(iconImage);
            icon.setFitWidth(16);
            icon.setFitHeight(16);
            icon.setPreserveRatio(true);
            title.setGraphic(icon);
        }

        GridPane rows = new GridPane();
        rows.setHgap(10);
        rows.setVgap(2);
        int row = 0;

        boolean dead = plant.isDead();
        addRow(rows, row++, "Stage", stageText(plant), dead);
        addRow(rows, row++, "Age", plant.getAge() + (plant.getAge() == 1 ? " day" : " days"), false);
        addRow(rows, row++, "Health", percent(plant.getHealth()), !dead && plant.getHealth() < HEALTH_WARNING);
        if (!dead) {
            java.util.List<String> problems = plant.getHealthProblems();
            if (problems.isEmpty()) {
                addRow(rows, row++, "Condition", plant.getHealth() < 1.0 ? "recovering" : "good", false);
            } else {
                addRow(rows, row++, "Losing health", String.join(", ", problems), true);
            }
        }
        addRow(rows, row++, "Hydration", percent(plant.getHydration()),
            !dead && (plant.getHydration() < Config.HYDRATION_DRY_LIMIT
                || plant.getHydration() > Config.HYDRATION_WATERLOGGED_LIMIT));
        if (!dead) {
            if (plant.getGrowthStage() != GrowthStage.MATURE) {
                int days = plant.getDaysUntilMature();
                addRow(rows, row++, plant.isRegrowing() ? "Regrows in" : "Mature in",
                    days + (days == 1 ? " day" : " days"), false);
            }
            addRow(rows, row++, "Harvests left", String.valueOf(plant.getRemainingHarvests()), false);
            if (plant.isSoilInsufficient()) {
                addRow(rows, row++, "Soil", "Quality " + percent(bed.getSoil().getQuality())
                    + " is too low for this plant", true);
            }
            if (plant.getPests().isEmpty()) {
                addRow(rows, row++, "Pests", "none", false);
            } else {
                for (Pest pest : plant.getPests()) {
                    addRow(rows, row++, pest.getType().getDisplayName(), "severity " + percent(pest.getSeverity()), true);
                }
            }
        }

        VBox layout = new VBox(4, title, rows);
        layout.setPadding(new Insets(6, 10, 6, 10));

        tooltip.setGraphic(layout);
    }

    private static Image icon(String plantName) {
        if (!ICONS.containsKey(plantName)) {
            File file = AppAsset.resolve("assets/" + plantName.toLowerCase(Locale.ROOT) + "_icon.png");
            ICONS.put(plantName, file.exists() ? new Image(file.toURI().toString()) : null);
        }
        return ICONS.get(plantName);
    }

    private static String stageText(Plant plant) {
        String name = plant.getGrowthStage().name();
        String text = name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
        return plant.getGrowthStage() == GrowthStage.DEAD ? text + " (click to remove)" : text;
    }

    private static String percent(double value) {
        return Math.round(value * 100) + " %";
    }

    private static void addRow(GridPane rows, int row, String name, String value, boolean warning) {
        Label nameLabel = new Label(name);
        nameLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 11px;");
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-text-fill: " + (warning ? WARNING : NORMAL) + "; -fx-font-size: 11px;"
            + (warning ? " -fx-font-weight: bold;" : ""));
        rows.add(nameLabel, 0, row);
        rows.add(valueLabel, 1, row);
    }
}
