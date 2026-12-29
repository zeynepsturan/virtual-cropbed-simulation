package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import vrscb.model.Backyard;
import vrscb.model.Pest;
import vrscb.model.PestType;
import vrscb.model.Plant;
import vrscb.model.RaisedBed;

import java.io.File;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Top-down picture of the backyard. It shows the beds and plants of the {@link Backyard} model
 * and keeps no garden data of its own; {@link #refresh()} draws the model again.
 */
public class TopDownGardenView extends ScrollPane {

    private static final String BG_DEEP = AppStyles.BG_DEEP;
    private static final String LIME = AppStyles.LIME;
    /** Space kept free for the vertical scroll bar when there are more beds than fit on the screen. */
    private static final double SCROLL_BAR_SPACE = 14;
    /** Above this soil moisture the picture of the wet soil is used. */
    private static final double WET_SOIL_MOISTURE = 0.60;

    private final Backyard backyard;
    /** Size of one grass tile and one place of a bed; it grows with the window. */
    private double tileSize = BASE_TILE;
    private static final double BASE_TILE = 60, MAX_TILE = 110;
    /** Size of the garden view in the default 1000 x 650 window, where a tile is 60 px. */
    private static final double BASE_VIEW_WIDTH = 800, BASE_VIEW_HEIGHT = 470;

    private Image grassTileImage;
    private Image grassTuftImage;

    private GridPane grassGrid;
    private Pane bedLayer;
    private final RainOverlay rainOverlay = new RainOverlay();

    private double viewWidth, viewHeight;
    private int gridCols, gridRows;
    private double gridOffsetX, gridOffsetY;
    /** Label shown while the backyard has no bed. */
    private Label emptyHint;

    /**
     * What is drawn for one bed. It is kept between refreshes, so the nodes (and a tooltip that
     * is open) stay the same while the model changes every simulated day.
     */
    private static final class BedView {
        final RaisedBedNode node;
        final HBox controls;
        final String name;
        final Plant[] shownPlants;

        BedView(RaisedBedNode node, HBox controls, String name, int capacity) {
            this.node = node;
            this.controls = controls;
            this.name = name;
            this.shownPlants = new Plant[capacity];
        }
    }

    private final Map<RaisedBed, BedView> bedViews = new IdentityHashMap<>();

    /** A click on a slot of a bed (the slot number starts at 0). */
    public interface SlotClickCallback {
        void onSlotClicked(RaisedBed bed, int slotIdx);
    }

    private SlotClickCallback emptySlotCallback;
    private SlotClickCallback plantSlotCallback;
    private Consumer<RaisedBed> removeBedCallback = bed -> { };
    private Consumer<RaisedBed> resizeBedCallback = bed -> { };

    public void setOnEmptySlotClicked(SlotClickCallback callback) {
        this.emptySlotCallback = callback;
    }

    public void setOnPlantSlotClicked(SlotClickCallback callback) {
        this.plantSlotCallback = callback;
    }

    /** Called when the Gardener presses the remove button of a bed (the GUI asks for confirmation, FR-6). */
    public void setOnRemoveBedRequested(Consumer<RaisedBed> callback) {
        this.removeBedCallback = callback;
    }

    /** Called when the Gardener presses the capacity button of a bed (FR-5). */
    public void setOnResizeBedRequested(Consumer<RaisedBed> callback) {
        this.resizeBedCallback = callback;
    }

    public TopDownGardenView(Backyard backyard) {
        this.backyard = Objects.requireNonNull(backyard, "backyard");
        loadAssets();
        createUI();
    }

    /** Draws the beds, plants and pests of the model again. Call it after every change of the model. */
    public void refresh() {
        buildGrid();
    }

    /** Applies a subtle shade over the garden for the duration of a rainy day. */
    public void setRainy(boolean rainy) {
        rainOverlay.setRainy(rainy);
    }

    /** Advances the rain only while the simulation is running; paused rain stays in place. */
    public void advanceRain(double elapsedSeconds, boolean simulationRunning) {
        rainOverlay.advance(elapsedSeconds, simulationRunning);
    }

    private void loadAssets() {
        try {
            File tileFile = AppAsset.resolve("assets/grass_tile.png");
            if (tileFile.exists()) grassTileImage = new Image(tileFile.toURI().toString());

            File tuftFile = AppAsset.resolve("assets/grass_tuft.png");
            if (tuftFile.exists()) grassTuftImage = new Image(tuftFile.toURI().toString());
        } catch (Exception e) {
            System.out.println("Could not load the grass pictures: " + e.getMessage());
        }
    }

    private void createUI() {
        grassGrid = new GridPane();
        grassGrid.setHgap(0);
        grassGrid.setVgap(0);
        grassGrid.setAlignment(Pos.TOP_LEFT);

        bedLayer = new Pane();
        bedLayer.setPickOnBounds(false);

        emptyHint = new Label("There is no bed yet. Press \"Add Bed\" to start.");
        emptyHint.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold; "
            + "-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 10px; -fx-padding: 8 14 8 14;");
        emptyHint.setMouseTransparent(true);

        StackPane world = new StackPane(grassGrid, bedLayer, rainOverlay, emptyHint);
        world.setAlignment(Pos.TOP_LEFT);
        StackPane.setAlignment(emptyHint, Pos.CENTER);

        setHbarPolicy(ScrollBarPolicy.NEVER);
        setVbarPolicy(ScrollBarPolicy.AS_NEEDED);

        widthProperty().addListener((obs, oldW, newW) -> setViewSize(newW.doubleValue(), viewHeight));
        heightProperty().addListener((obs, oldH, newH) -> setViewSize(viewWidth, newH.doubleValue()));

        setContent(world);
        setFitToWidth(true);
        setFitToHeight(true);
        setStyle("-fx-background: " + BG_DEEP + "; -fx-background-color: " + BG_DEEP + "; -fx-border-color: transparent; -fx-padding: 0;");
    }

    private static final class RainOverlay extends Region {
        private static final double DROP_SPEED_MIN = 210;
        private static final double DROP_SPEED_RANGE = 90;
        private final Canvas canvas = new Canvas();
        private final Random random = new Random();
        private double[] dropX = new double[0];
        private double[] dropY = new double[0];
        private double[] dropSpeed = new double[0];
        private boolean rainy;

        RainOverlay() {
            getChildren().add(canvas);
            setMouseTransparent(true);
            setVisible(false);
        }

        void setRainy(boolean rainy) {
            this.rainy = rainy;
            setVisible(rainy);
            if (rainy && dropX.length == 0) initializeDrops();
            redraw();
        }

        void advance(double elapsedSeconds, boolean simulationRunning) {
            if (!rainy || !simulationRunning || elapsedSeconds <= 0) return;
            double width = canvas.getWidth();
            double height = canvas.getHeight();
            for (int i = 0; i < dropX.length; i++) {
                dropY[i] += dropSpeed[i] * elapsedSeconds;
                dropX[i] -= dropSpeed[i] * elapsedSeconds * 0.38;
                if (dropY[i] > height) {
                    dropX[i] = random.nextDouble() * width;
                    dropY[i] = -20;
                } else if (dropX[i] < -20) {
                    dropX[i] = width + 10;
                }
            }
            redraw();
        }

        @Override
        protected void layoutChildren() {
            double width = getWidth();
            double height = getHeight();
            boolean resized = canvas.getWidth() != width || canvas.getHeight() != height;
            if (canvas.getWidth() != width) canvas.setWidth(width);
            if (canvas.getHeight() != height) canvas.setHeight(height);
            canvas.relocate(0, 0);
            if (resized) initializeDrops();
            redraw();
        }

        private void initializeDrops() {
            double width = canvas.getWidth();
            double height = canvas.getHeight();
            int count = Math.max(24, Math.min(160, (int) (width * height / 6500)));
            dropX = new double[count];
            dropY = new double[count];
            dropSpeed = new double[count];
            for (int i = 0; i < count; i++) {
                dropX[i] = random.nextDouble() * width;
                dropY[i] = random.nextDouble() * height;
                dropSpeed[i] = DROP_SPEED_MIN + random.nextDouble() * DROP_SPEED_RANGE;
            }
        }

        private void redraw() {
            double width = canvas.getWidth();
            double height = canvas.getHeight();
            if (width <= 0 || height <= 0) return;

            GraphicsContext graphics = canvas.getGraphicsContext2D();
            graphics.clearRect(0, 0, width, height);
            graphics.setFill(Color.rgb(20, 32, 76, 0.22));
            graphics.fillRect(0, 0, width, height);
            graphics.setStroke(Color.rgb(250, 252, 255, 0.90));
            graphics.setLineWidth(1.3);
            for (int i = 0; i < dropX.length; i++) {
                graphics.strokeLine(dropX[i], dropY[i], dropX[i] - 6, dropY[i] + 16);
            }
        }
    }

    private void setViewSize(double width, double height) {
        viewWidth = width;
        viewHeight = height;
        // A bigger (for example maximized) window shows bigger beds and plants, not only more grass.
        double scale = Math.min(width / BASE_VIEW_WIDTH, height / BASE_VIEW_HEIGHT);
        double newTile = Math.max(BASE_TILE, Math.min(MAX_TILE, Math.floor(BASE_TILE * scale)));
        if (width > 0 && height > 0 && newTile != tileSize) {
            tileSize = newTile;
            for (BedView view : bedViews.values()) {
                view.node.clearPests();
            }
            bedViews.clear();                       // the beds are drawn again in the new size
            grassGrid.getChildren().clear();
        }
        buildGrid();
    }

    /** Rows needed to show all beds when the garden is {@code cols} tiles wide. */
    private int neededRows(int cols) {
        int curCol = 1, curRow = 1, lineMaxRows = 0;
        for (RaisedBed bed : backyard.getBeds()) {
            int bedRows = bed.getCapacity() <= 5 ? 1 : 2;
            int bedCols = (int) Math.ceil(bed.getCapacity() / (double) bedRows);
            if (curCol + bedCols + 1 > cols) {
                curCol = 1;
                curRow += lineMaxRows + 2;
                lineMaxRows = 0;
            }
            curCol += bedCols + 2;
            lineMaxRows = Math.max(lineMaxRows, bedRows);
        }
        return curRow + lineMaxRows + 1;
    }

    private void buildGrid() {
        if (viewWidth <= 0 || viewHeight <= 0) return;

        double availableWidth = viewWidth;
        int cols = Math.max(1, (int) Math.ceil(availableWidth / tileSize));
        // The grass fills the whole view, also the last tile that is only partly visible.
        int viewRows = Math.max(1, (int) Math.ceil(viewHeight / tileSize));
        // The beds must fit in the rows that are fully visible, otherwise the view scrolls.
        int fullRows = Math.max(1, (int) Math.floor(viewHeight / tileSize));
        boolean scroll = neededRows(cols) > fullRows;
        if (scroll) {
            // A scroll bar will appear, so the garden gets a little narrower.
            availableWidth = viewWidth - SCROLL_BAR_SPACE;
            cols = Math.max(1, (int) Math.ceil(availableWidth / tileSize));
        }
        int rows = scroll ? Math.max(viewRows, neededRows(cols)) : viewRows;
        // Without this the slightly larger grass would always show a scroll bar.
        setVbarPolicy(scroll ? ScrollBarPolicy.AS_NEEDED : ScrollBarPolicy.NEVER);
        // The grass is built again only when the size of the garden changes.
        boolean sameGrid = cols == gridCols && rows == gridRows && !grassGrid.getChildren().isEmpty();
        gridCols = cols;
        gridRows = rows;
        gridOffsetX = (availableWidth - gridCols * tileSize) / 2.0;
        gridOffsetY = scroll ? 0 : (viewHeight - gridRows * tileSize) / 2.0;

        if (!sameGrid) {
            grassGrid.getChildren().clear();
            Random random = new Random(1337);
            for (int r = 0; r < gridRows; r++) {
                for (int c = 0; c < gridCols; c++) {
                    boolean hasTuft = random.nextDouble() < 0.20;
                    grassGrid.add(createGrassTile(r, c, hasTuft), c, r);
                }
            }
        }

        layoutBeds();
    }

    private void layoutBeds() {
        emptyHint.setVisible(backyard.getBeds().isEmpty());
        if (gridCols <= 0 || gridRows <= 0) return;

        // Forget the beds that are not in the model any more.
        bedViews.entrySet().removeIf(entry -> {
            if (backyard.getBeds().contains(entry.getKey())) return false;
            entry.getValue().node.dispose();
            return true;
        });

        List<Node> wanted = new ArrayList<>();
        int curCol = 1, curRow = 1, lineMaxRows = 0;

        for (RaisedBed modelBed : backyard.getBeds()) {
            BedView view = bedViews.get(modelBed);
            if (view == null || view.node.getCapacity() != modelBed.getCapacity()
                    || !view.name.equals(modelBed.getName())) {
                if (view != null) view.node.dispose();
                view = createBedView(modelBed);
                bedViews.put(modelBed, view);
            }
            RaisedBedNode bed = view.node;
            int cols = bed.getCols(), rows = bed.getRows();

            if (curCol + cols + 1 > gridCols) {
                curCol = 1;
                curRow += lineMaxRows + 2;
                lineMaxRows = 0;
            }

            bed.setLayoutX(gridOffsetX + curCol * tileSize - bed.getSoilOffsetX());
            bed.setLayoutY(gridOffsetY + curRow * tileSize - bed.getSoilOffsetY());
            view.controls.setLayoutX(bed.getLayoutX() + 8);
            view.controls.setLayoutY(bed.getLayoutY() + 6);

            // The soil picture is wet after watering and dry again when the moisture falls.
            bed.setWatered(modelBed.getSoil().getMoisture() > WET_SOIL_MOISTURE);
            showPlants(modelBed, view);

            wanted.add(bed);
            wanted.add(view.controls);

            curCol += cols + 2;
            lineMaxRows = Math.max(lineMaxRows, rows);
        }

        if (!wanted.equals(bedLayer.getChildren())) {
            bedLayer.getChildren().setAll(wanted);
        }
    }

    private BedView createBedView(RaisedBed modelBed) {
        RaisedBedNode bed = new RaisedBedNode(modelBed.getCapacity(), tileSize);
        bed.setOnSlotClicked(slot -> {
            if (modelBed.getPlantAt(slot) == null) {
                if (emptySlotCallback != null) emptySlotCallback.onSlotClicked(modelBed, slot);
            } else if (plantSlotCallback != null) {
                plantSlotCallback.onSlotClicked(modelBed, slot);
            }
        });
        return new BedView(bed, createBedControls(modelBed), modelBed.getName(), modelBed.getCapacity());
    }

    /**
     * Draws the plants of the model bed and the pests that sit on them. A plant that is already
     * shown keeps its node and tooltip and only gets new values.
     */
    private void showPlants(RaisedBed modelBed, BedView view) {
        RaisedBedNode bedNode = view.node;
        for (int slot = 0; slot < modelBed.getCapacity(); slot++) {
            Plant plant = modelBed.getPlantAt(slot);
            if (plant == null) {
                if (bedNode.hasPlant(slot)) bedNode.removePlant(slot);
                bedNode.setPlantHealthWarning(slot, false);
                view.shownPlants[slot] = null;
                bedNode.showPests(slot, new ArrayList<>());
                continue;
            }

            if (view.shownPlants[slot] != plant || !bedNode.hasPlant(slot)) {
                bedNode.setPlant(slot, PlantImages.of(plant), PlantTooltip.create(plant, modelBed));
                view.shownPlants[slot] = plant;
            } else {
                bedNode.setPlantImage(slot, PlantImages.of(plant));
                PlantTooltip.update(bedNode.getPlantTooltip(slot), plant, modelBed);
            }

            List<PestType> pests = new ArrayList<>();
            for (Pest pest : plant.getPests()) {
                pests.add(pest.getType());
            }
            bedNode.showPests(slot, pests);
            // A dead plant already has its own picture, so it gets no health warning.
            bedNode.setPlantHealthWarning(slot,
                !plant.isDead() && plant.getHealth() < PlantTooltip.HEALTH_WARNING);
        }
    }

    /** The small bar on the back wall of a bed: its name, a capacity button and a remove button. */
    private HBox createBedControls(RaisedBed modelBed) {
        Label name = new Label(modelBed.getName());
        name.setStyle("-fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold;");

        Button resize = createSmallButton("\u270E", "Change the capacity of " + modelBed.getName());
        resize.setOnAction(e -> resizeBedCallback.accept(modelBed));
        Button remove = createSmallButton("\u2715", "Remove " + modelBed.getName());
        remove.setOnAction(e -> removeBedCallback.accept(modelBed));

        HBox controls = new HBox(4, name, resize, remove);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(1, 4, 1, 6));
        controls.setStyle("-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 8px;");
        return controls;
    }

    private Button createSmallButton(String symbol, String tip) {
        Button button = new Button(symbol);
        button.setPrefSize(18, 18);
        button.setMinSize(18, 18);
        button.setPadding(Insets.EMPTY);
        String normal = "-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 11px; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + LIME + "; -fx-text-fill: " + AppStyles.BG + "; -fx-font-size: 11px; "
            + "-fx-background-radius: 9px; -fx-cursor: hand;";
        button.setStyle(normal);
        button.setOnMouseEntered(e -> button.setStyle(hover));
        button.setOnMouseExited(e -> button.setStyle(normal));
        button.setTooltip(new Tooltip(tip));
        return button;
    }

    private StackPane createGrassTile(int row, int col, boolean hasTuft) {
        StackPane cell = new StackPane();
        cell.setPrefSize(tileSize, tileSize);
        cell.setMinSize(tileSize, tileSize);
        cell.setMaxSize(tileSize, tileSize);

        if (grassTileImage != null) {
            ImageView tileView = new ImageView(grassTileImage);
            tileView.setFitWidth(tileSize + 2);
            tileView.setFitHeight(tileSize + 2);
            tileView.setSmooth(true);
            tileView.setClip(new Rectangle(tileSize, tileSize));
            cell.getChildren().add(tileView);
        } else {
            Region fallbackTile = new Region();
            fallbackTile.setPrefSize(tileSize, tileSize);
            fallbackTile.setStyle("-fx-background-color: " + AppStyles.GRASS_FALLBACK + ";");
            cell.getChildren().add(fallbackTile);
        }

        if (hasTuft && grassTuftImage != null) {
            ImageView tuftView = new ImageView(grassTuftImage);
            tuftView.setFitWidth(tileSize);
            tuftView.setFitHeight(tileSize);
            tuftView.setSmooth(true);
            cell.getChildren().add(tuftView);
        }

        Region hoverOverlay = new Region();
        hoverOverlay.setPrefSize(tileSize, tileSize);
        hoverOverlay.setStyle("-fx-border-color: transparent;");
        cell.getChildren().add(hoverOverlay);

        cell.setOnMouseEntered(e -> {
            hoverOverlay.setStyle("-fx-border-color: " + LIME + "; -fx-border-width: 1.5px;");
            cell.setStyle("");
        });
        cell.setOnMouseExited(e -> hoverOverlay.setStyle("-fx-border-color: transparent;"));

        return cell;
    }
}