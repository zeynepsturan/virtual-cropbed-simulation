package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.*;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import javafx.animation.KeyValue;
import vrscb.model.PestType;

import java.io.File;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;

public class RaisedBedNode extends Group {

    private static final String LIME = "#ccf231";
    private static final double A_CELL = 128, A_T = 28, A_INNER = 40, A_FACE = 56;

    private static Image postBack, backMid, side, frontMid, postFront, soilDry;
    private static final Map<PestType, Image[]> pestFrames = new EnumMap<>(PestType.class);
    private static boolean loaded;

    private final int capacity, cols, rows;
    private final double cell, t, inner, face;
    private final double soilX, soilY, soilW, soilH, totalW, totalH;

    private final Rectangle soil;
    private final Group plantLayer = new Group();
    private final Map<Integer, ImageView> plantViews = new HashMap<>();
    private final Map<Integer, Tooltip> plantTooltips = new HashMap<>();
    private final Map<Integer, Rectangle> slotRects = new HashMap<>();
    private final Map<ImageView, Timeline> pestAnimations = new HashMap<>();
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

        // Zemine düşen gölge
        Rectangle shadow = rect(3, 6, totalW, totalH, Color.rgb(25, 70, 20, 0.45));
        shadow.setArcWidth(8); shadow.setArcHeight(8);
        shadow.setEffect(new GaussianBlur(6));
        getChildren().add(shadow);

        // Toprak
        soil = rect(soilX, soilY, soilW, soilH, pat(soilDry, soilX, soilY, cell, cell));
        getChildren().add(soil);

        // Gölge şeridi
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

        // Bitki katmanı
        plantLayer.setMouseTransparent(false);
        getChildren().add(plantLayer);

        // Ön katman
        getChildren().add(rect(t, frontY, soilW, t + face, pat(frontMid, t, frontY, cell, t + face)));
        getChildren().add(rect(0, frontY, t, t + face, pat(postFront, 0, frontY, t, t + face)));
        getChildren().add(rect(totalW - t, frontY, t, t + face, pat(postFront, totalW - t, frontY, t, t + face)));

        // Hücre etkileşim katmanı
        for (int i = 0; i < cols * rows; i++) {
            double cx = soilX + (i % cols) * cell;
            double cy = soilY + (i / cols) * cell;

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

    /** Slot içine bitki görselini ekler ve bitkinin kendi logosuyla özel Tooltip bağlar. */
    public void setPlant(int slotIndex, Image plantImage, String plantName, int currentDay, String stage, double moisture, double health) {
        if (slotIndex < 0 || slotIndex >= cols * rows) return;

        removePlant(slotIndex);

        if (plantImage == null) return;

        ImageView iv = new ImageView(plantImage);
        iv.setSmooth(true);
        iv.setPreserveRatio(true);

        double plantWidth = cell * 1.10;
        iv.setFitWidth(plantWidth);

        double cx = getSlotCenterX(slotIndex);
        double cy = getSlotCenterY(slotIndex);

        double imgHeight = plantImage.getHeight() * (plantWidth / plantImage.getWidth());

        iv.setLayoutX(cx - (plantWidth / 2.0));
        iv.setLayoutY(cy - (imgHeight / 2.0) - (cell * 0.10));

        // Özel Görselli Tooltip Hazırlama
        Tooltip tooltip = createCustomPlantTooltip(plantName, currentDay, stage, moisture, health);
        Tooltip.install(iv, tooltip);

        Rectangle slotRect = slotRects.get(slotIndex);
        if (slotRect != null) {
            Tooltip.install(slotRect, tooltip);
        }

        plantViews.put(slotIndex, iv);
        plantTooltips.put(slotIndex, tooltip);
        plantLayer.getChildren().add(iv);
    }

    public void removePlant(int slotIndex) {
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
        if (slotIndex < 0 || slotIndex >= cols * rows) {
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
        if (Math.random() < 0.5) pest.setScaleX(-1);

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

    public void removePest(ImageView pest) {
        Timeline animation = pestAnimations.remove(pest);
        if (animation != null) animation.stop();
        plantLayer.getChildren().remove(pest);
    }

    public void clearPests() {
        for (Timeline animation : pestAnimations.values()) animation.stop();
        for (ImageView pest : pestAnimations.keySet()) plantLayer.getChildren().remove(pest);
        pestAnimations.clear();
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

    /** İkon grafikli özel Tooltip üretici */
    /** Adının yanında küçük ikon/emoji içeren kompakt Tooltip üretici */
private Tooltip createCustomPlantTooltip(String plantName, int day, String stage, double moisture, double health) {
    // İkon kontrolü (assets/bitkiadı_icon.png)
    String iconPath = "assets/" + plantName.toLowerCase() + "_icon.png";
    File iconFile = AppAsset.resolve(iconPath);
    
    // İkon varsa adının yanına görsel eklemek için ImageView, yoksa Varsayılan İsim
    String formattedTitle = capitalize(plantName);
    
    Tooltip tooltip = new Tooltip();
    
    // Metin içeriği
    String content = String.format(
        "📅 Growth Day: Day %d\n" +
        "📈 Stage: %s\n" +
        "💧 Moisture: %d%%\n" +
        "💚 Health: %d%%",
        day, stage, (int)(moisture * 100), (int)(health * 100)
    );

    Label titleLabel = new Label(" " + formattedTitle);
    titleLabel.setStyle("-fx-text-fill: #ccf231; -fx-font-size: 12px; -fx-font-weight: bold;");

    if (iconFile.exists()) {
        ImageView iconView = new ImageView(new Image(iconFile.toURI().toString()));
        iconView.setFitWidth(16);
        iconView.setFitHeight(16);
        iconView.setPreserveRatio(true);
        iconView.setSmooth(true);
        titleLabel.setGraphic(iconView);
    }

    Label infoLabel = new Label(content);
    infoLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 11px;");

    VBox layout = new VBox(4, titleLabel, infoLabel);
    layout.setPadding(new Insets(6, 10, 6, 10));

    tooltip.setGraphic(layout);
    tooltip.setText(null);
    tooltip.setShowDelay(Duration.millis(120));
    tooltip.setHideDelay(Duration.millis(100));
    tooltip.setStyle(
        "-fx-background-color: #262324; " +
        "-fx-border-color: #3a3638; " +
        "-fx-border-width: 1px; " +
        "-fx-border-radius: 8px; " +
        "-fx-background-radius: 8px; " +
        "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.6), 10, 0, 0, 4);"
    );

    return tooltip;
}

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return "";
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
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