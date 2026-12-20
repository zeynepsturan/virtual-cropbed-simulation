package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.*;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import javafx.animation.KeyValue;
import vrscb.model.PestType;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

public class RaisedBedNode extends Group {

    private static final String LIME = "#ccf231";
    private static final double A_CELL = 128, A_T = 28, A_INNER = 40, A_FACE = 56;

    private static Image postBack, backMid, side, frontMid, postFront, soilDry;
    private static Image warningIcon;
    private static final Map<PestType, Image[]> pestFrames = new EnumMap<>(PestType.class);
    private static final Map<Image, Double> OPAQUE_TOP_CACHE = new HashMap<>();
    private static boolean loaded;

    private final int capacity, cols, rows;
    private final double cell, t, inner, face;
    private final double soilX, soilY, soilW, soilH, totalW, totalH;

    private final Rectangle soil;
    private final Group plantLayer = new Group();
    private final Map<Integer, ImageView> plantViews = new HashMap<>();
    private final Map<Integer, ImageView> healthWarningViews = new HashMap<>();
    private final Map<Integer, ScaleTransition> healthWarningAnimations = new HashMap<>();
    private final Map<Integer, Tooltip> plantTooltips = new HashMap<>();
    private final Map<Integer, Rectangle> slotRects = new HashMap<>();
    private final Map<ImageView, Timeline> pestAnimations = new HashMap<>();
    /** The pests shown in each slot, so they are drawn again only when they change. */
    private final Map<Integer, List<PestType>> shownPestTypes = new HashMap<>();
    private final Map<Integer, List<ImageView>> shownPestViews = new HashMap<>();
    private IntConsumer onSlotClicked = i -> {};

    private static Image load(String name) {
        File f = AppAsset.resolve("assets/" + name);
        return f.exists() ? new Image(f.toURI().toString()) : null;
    }

    private static void ensureLoaded() {
        if (loaded) return;
        postBack  = load("bed_post_back.png");
        backMid   = load("bed_back_mid.png");
        side      = load("bed_side.png");
        frontMid  = load("bed_front_mid.png");
        postFront = load("bed_post_front.png");
        soilDry   = load("soil_dry.png");
        loaded = true;
    }

    private static Paint pat(Image img, double x, double y, double w, double h) {
        return img == null ? Color.MAGENTA : new ImagePattern(img, x, y, w, h, false);
    }

    private static Rectangle rect(double x, double y, double w, double h, Paint fill) {
        Rectangle r = new Rectangle(x, y, w, h);
        r.setFill(fill);
        r.setMouseTransparent(true);
        return r;
    }

    public RaisedBedNode(int capacity, double tileSize) {
        ensureLoaded();
        this.capacity = capacity;
        this.rows = capacity <= 5 ? 1 : 2;
        this.cols = (int) Math.ceil(capacity / (double) rows);
        this.cell = tileSize;

        double k = tileSize / A_CELL;
        this.t     = Math.round(A_T * k);
        this.inner = Math.round(A_INNER * k);
        this.face  = Math.round(A_FACE * k);

        soilX = t;
        soilY = t + inner;
        soilW = cols * cell;
        soilH = rows * cell;
        totalW = soilW + 2 * t;
        double frontY = soilY + soilH;
        totalH = frontY + t + face;

        // Shadow on the ground
        Rectangle shadow = rect(3, 6, totalW, totalH, Color.rgb(25, 70, 20, 0.45));
        shadow.setArcWidth(8); shadow.setArcHeight(8);
        shadow.setEffect(new GaussianBlur(6));
        getChildren().add(shadow);

        // Toprak
        soil = rect(soilX, soilY, soilW, soilH, pat(soilDry, soilX, soilY, cell, cell));
        getChildren().add(soil);

        // Shadow strip below the back wall
        Rectangle strip = rect(soilX, soilY, soilW, 8, new LinearGradient(0, 0, 0, 1, true,
                CycleMethod.NO_CYCLE, new Stop(0, Color.rgb(0, 0, 0, 0.35)), new Stop(1, Color.TRANSPARENT)));
        getChildren().add(strip);

        // Arka katman
        getChildren().add(rect(t, 0, soilW, t + inner, pat(backMid, t, 0, cell, t + inner)));
        double sideLen = inner + soilH;
        getChildren().add(rect(0, t, t, sideLen, pat(side, 0, t, t, cell)));
        getChildren().add(rect(totalW - t, t, t, sideLen, pat(side, totalW - t, t, t, cell)));
        getChildren().add(rect(0, 0, t, t, pat(postBack, 0, 0, t, t)));
        getChildren().add(rect(totalW - t, 0, t, t, pat(postBack, totalW - t, 0, t, t)));

        // Plant layer
        plantLayer.setMouseTransparent(false);
        getChildren().add(plantLayer);

        // Front wall
        getChildren().add(rect(t, frontY, soilW, t + face, pat(frontMid, t, frontY, cell, t + face)));
        getChildren().add(rect(0, frontY, t, t + face, pat(postFront, 0, frontY, t, t + face)));
        getChildren().add(rect(totalW - t, frontY, t, t + face, pat(postFront, totalW - t, frontY, t, t + face)));

        // Clickable slots. With an odd capacity in two rows, the last cell is not a place for a
        // plant: it is covered with wood and cannot be clicked.
        for (int i = 0; i < cols * rows; i++) {
            double cx = soilX + (i % cols) * cell;
            double cy = soilY + (i / cols) * cell;

            if (i >= capacity) {
                Rectangle block = rect(cx, cy, cell, cell, pat(backMid, cx, cy, cell, cell));
                block.setStroke(Color.rgb(60, 35, 15, 0.6));
                block.setStrokeType(javafx.scene.shape.StrokeType.INSIDE);
                getChildren().add(block);
                continue;
            }

            Rectangle slot = new Rectangle(cx, cy, cell, cell);
            slot.setFill(Color.TRANSPARENT);
            slot.setStrokeType(javafx.scene.shape.StrokeType.INSIDE);
            final int index = i;
            slot.setOnMouseEntered(e -> { slot.setStroke(Color.web(LIME)); slot.setStrokeWidth(1.5); });
            slot.setOnMouseExited(e -> slot.setStroke(null));
            slot.setOnMouseClicked(e -> onSlotClicked.accept(index));
            getChildren().add(slot);
            slotRects.put(i, slot);
        }
    }

    /** Puts the picture of a plant in a slot and installs its tooltip. */
    public void setPlant(int slotIndex, Image plantImage, Tooltip tooltip) {
        if (slotIndex < 0 || slotIndex >= capacity) return;

        removePlant(slotIndex);

        if (plantImage == null) return;

        ImageView iv = new ImageView(plantImage);
        iv.setSmooth(true);
        iv.setPreserveRatio(true);
        iv.setFitWidth(cell * 1.10);
        placePlantView(iv, slotIndex, plantImage);

        Tooltip.install(iv, tooltip);

        Rectangle slotRect = slotRects.get(slotIndex);
        if (slotRect != null) {
            Tooltip.install(slotRect, tooltip);
        }

        plantViews.put(slotIndex, iv);
        plantTooltips.put(slotIndex, tooltip);
        plantLayer.getChildren().add(iv);
    }

    /** Centres the picture of a plant in its slot. */
    private void placePlantView(ImageView iv, int slotIndex, Image plantImage) {
        double plantWidth = cell * 1.10;
        double imgHeight = plantImage.getHeight() * (plantWidth / plantImage.getWidth());
        iv.setLayoutX(getSlotCenterX(slotIndex) - (plantWidth / 2.0));
        iv.setLayoutY(getSlotCenterY(slotIndex) - (imgHeight / 2.0) - (cell * 0.10));
        ImageView warning = healthWarningViews.get(slotIndex);
        if (warning != null) {
            positionHealthWarning(slotIndex, warning);
        }
    }

    /** Shows a pulsing warning above a plant whose health is critical. */
    public void setPlantHealthWarning(int slotIndex, boolean critical) {
        ImageView plant = plantViews.get(slotIndex);
        if (!critical || plant == null) {
            removeHealthWarning(slotIndex);
            return;
        }

        ImageView warning = healthWarningViews.get(slotIndex);
        if (warning == null) {
            if (warningIcon == null) {
                warningIcon = loadRequired("warning_icon.png");
            }
            warning = new ImageView(warningIcon);
            warning.setFitWidth(18);
            warning.setFitHeight(18);
            warning.setPreserveRatio(true);
            warning.setMouseTransparent(true);
            warning.setSmooth(true);
            healthWarningViews.put(slotIndex, warning);
            plantLayer.getChildren().add(warning);
            positionHealthWarning(slotIndex, warning);

            ScaleTransition pulse = new ScaleTransition(Duration.millis(800), warning);
            pulse.setFromX(1.0);
            pulse.setToX(1.15);
            pulse.setFromY(1.0);
            pulse.setToY(1.15);
            pulse.setCycleCount(Animation.INDEFINITE);
            pulse.setAutoReverse(true);
            pulse.setInterpolator(Interpolator.EASE_BOTH);
            healthWarningAnimations.put(slotIndex, pulse);
            pulse.play();
        } else {
            positionHealthWarning(slotIndex, warning);
        }
        warning.toFront();
    }

    private void positionHealthWarning(int slotIndex, ImageView warning) {
        ImageView plant = plantViews.get(slotIndex);
        if (plant == null) return;

        double plantWidth = plant.getBoundsInLocal().getWidth();
        double plantHeight = plant.getBoundsInLocal().getHeight();
        double visibleTopY = plant.getLayoutY() + opaqueTop(plant.getImage()) * plantHeight;
        double iconCenterX = plant.getLayoutX() + plantWidth / 2.0;

        for (ImageView pest : shownPestViews.getOrDefault(slotIndex, List.of())) {
            double pestHeight = pest.getBoundsInLocal().getHeight();
            double pestTopY = pest.getLayoutY() + pest.getTranslateY()
                + opaqueTop(pest.getImage()) * pestHeight;
            if (pestTopY < visibleTopY) {
                visibleTopY = pestTopY;
                iconCenterX = pest.getLayoutX() + pest.getBoundsInLocal().getWidth() / 2.0;
            }
        }

        double iconSize = cell * 0.30;
        warning.setFitWidth(iconSize);
        warning.setFitHeight(iconSize);
        warning.setLayoutX(iconCenterX - iconSize / 2.0);
        warning.setLayoutY(visibleTopY - iconSize - 3);
    }

    /** Returns the first row containing a pixel with more than 10% opacity, normalized to image height. */
    private static double opaqueTop(Image image) {
        return OPAQUE_TOP_CACHE.computeIfAbsent(image, img -> {
            PixelReader pixels = img.getPixelReader();
            if (pixels == null) {
                throw new IllegalStateException("Unable to inspect plant or pest image pixels: " + img.getUrl());
            }
            int width = (int) img.getWidth();
            int height = (int) img.getHeight();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (pixels.getColor(x, y).getOpacity() > 0.1) {
                        return y / (double) height;
                    }
                }
            }
            return 0.0;
        });
    }

    private void removeHealthWarning(int slotIndex) {
        ScaleTransition pulse = healthWarningAnimations.remove(slotIndex);
        if (pulse != null) pulse.stop();
        ImageView warning = healthWarningViews.remove(slotIndex);
        if (warning != null) plantLayer.getChildren().remove(warning);
    }

    /** True if a plant picture is shown in the slot. */
    public boolean hasPlant(int slotIndex) {
        return plantViews.containsKey(slotIndex);
    }

    /** The tooltip of the plant in the slot, or null. Its content can be changed while it is shown. */
    public Tooltip getPlantTooltip(int slotIndex) {
        return plantTooltips.get(slotIndex);
    }

    /**
     * Changes the picture of the plant in the slot (for example when it grows) and keeps the
     * node and its tooltip, so a tooltip that is open does not disappear.
     */
    public void setPlantImage(int slotIndex, Image plantImage) {
        ImageView iv = plantViews.get(slotIndex);
        if (iv == null || plantImage == null || iv.getImage() == plantImage) return;
        iv.setImage(plantImage);
        placePlantView(iv, slotIndex, plantImage);
    }

    public void removePlant(int slotIndex) {
        removeHealthWarning(slotIndex);
        if (plantViews.containsKey(slotIndex)) {
            ImageView iv = plantViews.get(slotIndex);
            Tooltip tooltip = plantTooltips.get(slotIndex);

            if (tooltip != null) {
                Tooltip.uninstall(iv, tooltip);
                Rectangle slotRect = slotRects.get(slotIndex);
                if (slotRect != null) Tooltip.uninstall(slotRect, tooltip);
            }

            plantLayer.getChildren().remove(iv);
            plantViews.remove(slotIndex);
            plantTooltips.remove(slotIndex);
        }
    }

    public ImageView addPest(int slotIndex, PestType type) {
        if (slotIndex < 0 || slotIndex >= capacity) {
            throw new IllegalArgumentException("Invalid plant slot: " + slotIndex);
        }
        if (type == null) {
            throw new IllegalArgumentException("Pest type must not be null");
        }

        Image[] frames = getPestFrames(type);
        double width = cell * 0.8;
        double height = cell * 0.6;

        ImageView pest = new ImageView(frames[0]);
        pest.setFitWidth(width);
        pest.setFitHeight(height);
        pest.setPreserveRatio(true);
        pest.setSmooth(true);
        pest.setMouseTransparent(true);
        pest.setLayoutX(getSlotCenterX(slotIndex) - width / 2.0);
        double verticalOffset = type == PestType.ROOT_FLY ? -cell * 0.35 : cell * 0.15;
        pest.setLayoutY(getSlotCenterY(slotIndex) + verticalOffset - height / 2.0);
        if (slotIndex % 2 == 1) pest.setScaleX(-1);

        plantLayer.getChildren().add(pest);

        Timeline animation;
        if (type == PestType.ROOT_FLY) {
            animation = new Timeline(
                new KeyFrame(Duration.millis(225), event -> pest.setImage(frames[1]),
                    new KeyValue(pest.translateYProperty(), -cell * 0.08)),
                new KeyFrame(Duration.millis(450), event -> pest.setImage(frames[0]),
                    new KeyValue(pest.translateYProperty(), 0))
            );
        } else {
            animation = new Timeline(new KeyFrame(Duration.millis(450), event ->
                pest.setImage(pest.getImage() == frames[0] ? frames[1] : frames[0])
            ));
        }
        animation.setCycleCount(Animation.INDEFINITE);
        animation.play();
        pestAnimations.put(pest, animation);
        return pest;
    }

    /**
     * Shows exactly these pests in the slot. Nothing is redrawn when the pests are the same as
     * before, so the pictures do not jump at every refresh.
     */
    public void showPests(int slotIndex, List<PestType> types) {
        List<PestType> shown = shownPestTypes.getOrDefault(slotIndex, new ArrayList<>());
        if (shown.equals(types)) return;
        for (ImageView view : shownPestViews.getOrDefault(slotIndex, new ArrayList<>())) {
            removePest(view);
        }
        List<ImageView> views = new ArrayList<>();
        for (PestType type : types) {
            views.add(addPest(slotIndex, type));
        }
        shownPestTypes.put(slotIndex, new ArrayList<>(types));
        shownPestViews.put(slotIndex, views);
    }

    public void removePest(ImageView pest) {
        Timeline animation = pestAnimations.remove(pest);
        if (animation != null) animation.stop();
        plantLayer.getChildren().remove(pest);
    }

    public void clearPests() {
        for (Timeline animation : pestAnimations.values()) animation.stop();
        for (ImageView pest : pestAnimations.keySet()) plantLayer.getChildren().remove(pest);
        pestAnimations.clear();
        shownPestTypes.clear();
        shownPestViews.clear();
    }

    public void dispose() {
        clearPests();
        for (int slot : new ArrayList<>(healthWarningViews.keySet())) {
            removeHealthWarning(slot);
        }
    }

    private static Image[] getPestFrames(PestType type) {
        Image[] frames = pestFrames.get(type);
        if (frames == null) {
            String assetName;
            switch (type) {
                case APHID:
                    assetName = "pest_aphid";
                    break;
                case CATERPILLAR:
                    assetName = "pest_caterpillar";
                    break;
                case ROOT_FLY:
                    assetName = "pest_root_fly";
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported pest type: " + type);
            }
            frames = new Image[] {
                loadRequired(assetName + "_0.png"),
                loadRequired(assetName + "_1.png")
            };
            pestFrames.put(type, frames);
        }
        return frames;
    }

    private static Image loadRequired(String name) {
        File file = AppAsset.resolve("assets/" + name);
        if (!file.isFile()) {
            throw new IllegalStateException("Pest image not found: " + file.getAbsolutePath());
        }

        Image image = new Image(file.toURI().toString());
        if (image.isError()) {
            throw new IllegalStateException("Unable to load pest image: " + file.getAbsolutePath(), image.getException());
        }
        return image;
    }

    public int getCapacity() { return capacity; }
    public int getCols() { return cols; }
    public int getRows() { return rows; }

    public void setWatered(boolean watered) {
        // There is no picture of wet soil, so the dry soil is made darker.
        soil.setFill(pat(soilDry, soilX, soilY, cell, cell));
        soil.setEffect(watered ? new ColorAdjust(0, 0.1, -0.3, 0) : null);
    }

    public void setOnSlotClicked(IntConsumer handler) { this.onSlotClicked = handler; }

    public Group getPlantLayer() { return plantLayer; }

    public double getSlotCenterX(int i) { return soilX + (i % cols) * cell + cell / 2; }
    public double getSlotCenterY(int i) { return soilY + (i / cols) * cell + cell / 2; }

    public double getSoilOffsetX() { return soilX; }
    public double getSoilOffsetY() { return soilY; }
    public int getFootprintCols() { return (int) Math.ceil(totalW / cell); }
    public int getFootprintRows() { return rows; }
}