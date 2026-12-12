package vrscb.views;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import vrscb.model.PestType;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TopDownGardenView extends ScrollPane {

    private static final String BG_DEEP = AppStyles.BG_DEEP;
    private static final String LIME = AppStyles.LIME;
    private static final int MAX_BEDS = 10;
    private static final int MIN_CAP = 1, MAX_CAP = 10;
    private static final String[] PLANT_ASSETS = {
        "tomato", "pepper", "cucumber", "carrot", "radish",
        "spinach", "arugula", "beet", "lettuce", "bean", "pea",
        "basil", "mint", "parsley", "broccoli", "cauliflower", "cabbage"
    };

    private final double tileSize = 60;

    private Image grassTileImage;
    private Image grassTuftImage;
    
    private final Map<Integer, Image> plantImages = new HashMap<>();

    private GridPane grassGrid;
    private Pane bedLayer;

    private final List<Integer> bedCapacities = new ArrayList<>();
    private final Map<Integer, Map<Integer, Integer>> plantTypes = new HashMap<>();

    private int gridCols, gridRows;
    private double gridOffsetX, gridOffsetY;

    // Pop-up Callback Arayüzü
    public interface SlotClickCallback {
        void onEmptySlotClicked(String bedName, int currentCount, int maxCapacity, int bedIdx, int slotIdx);
    }

    private SlotClickCallback slotClickCallback;
    private PlantSlotClickCallback plantSlotClickCallback;

    public void setOnSlotClickCallback(SlotClickCallback callback) {
        this.slotClickCallback = callback;
    }

    public interface PlantSlotClickCallback {
        void onPlantSlotClicked(String bedName, int bedIdx, int slotIdx);
    }

    public void setOnPlantSlotClickCallback(PlantSlotClickCallback callback) {
        this.plantSlotClickCallback = callback;
    }

    public TopDownGardenView() {
        loadAssets();
        createUI();

        bedCapacities.addAll(List.of(3, 7, 10));

        setPlantType(0, 0, 1); // Tomato
        setPlantType(0, 1, 2); // Pepper
        setPlantType(0, 2, 5); // Radish

        setPlantType(1, 0, 1);
        setPlantType(1, 1, 2);
        setPlantType(1, 2, 3); // Cucumber
        setPlantType(1, 3, 4); // Carrot
    }

    public void addPlantToSlot(int bedIdx, int slotIdx, String plantName) {
        int assetType = getAssetIndexByName(plantName);
        if (assetType != -1) {
            setPlantType(bedIdx, slotIdx, assetType);
            layoutBeds();
        }
    }

    private int getAssetIndexByName(String plantName) {
        for (int i = 0; i < PLANT_ASSETS.length; i++) {
            if (PLANT_ASSETS[i].equalsIgnoreCase(plantName)) {
                return i + 1;
            }
        }
        return 1; // Bulunamazsa varsayılan Tomato
    }

    private void setPlantType(int bedIndex, int slotIndex, int type) {
        plantTypes.computeIfAbsent(bedIndex, k -> new HashMap<>()).put(slotIndex, type);
    }

    public boolean tryAddBed(String capacityText) {
        int capacity;
        try {
            capacity = Integer.parseInt(capacityText.trim());
        } catch (NumberFormatException ex) {
            showError("Bed kapasitesi 1 ile 10 arasında bir tam sayı olmalıdır.");
            return false;
        }
        if (capacity < MIN_CAP || capacity > MAX_CAP) {
            showError("Bed kapasitesi 1 ile 10 arasında bir tam sayı olmalıdır.");
            return false;
        }
        if (bedCapacities.size() >= MAX_BEDS) {
            showError("Bahçede en fazla " + MAX_BEDS + " bed olabilir.");
            return false;
        }
        bedCapacities.add(capacity);
        layoutBeds();
        return true;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void loadAssets() {
        try {
            File tileFile = AppAsset.resolve("assets/grass_tile.png");
            if (tileFile.exists()) grassTileImage = new Image(tileFile.toURI().toString());

            File tuftFile = AppAsset.resolve("assets/grass_tuft.png");
            if (tuftFile.exists()) grassTuftImage = new Image(tuftFile.toURI().toString());

            for (int i = 0; i < PLANT_ASSETS.length; i++) {
                File plantFile = AppAsset.resolve("assets/" + PLANT_ASSETS[i] + "_4_fruiting.png");
                if (plantFile.exists()) {
                    plantImages.put(i + 1, new Image(plantFile.toURI().toString()));
                }
            }
        } catch (Exception e) {
            System.out.println("Asset yükleme hatası: " + e.getMessage());
        }
    }

    private void createUI() {
        grassGrid = new GridPane();
        grassGrid.setHgap(0);
        grassGrid.setVgap(0);
        grassGrid.setAlignment(Pos.CENTER);

        bedLayer = new Pane();
        bedLayer.setPickOnBounds(false);

        StackPane world = new StackPane(grassGrid, bedLayer);

        setHbarPolicy(ScrollBarPolicy.NEVER);
        setVbarPolicy(ScrollBarPolicy.NEVER);

        widthProperty().addListener((obs, oldW, newW) -> buildGrid(newW.doubleValue(), getHeight()));
        heightProperty().addListener((obs, oldH, newH) -> buildGrid(getWidth(), newH.doubleValue()));

        setContent(world);
        setFitToWidth(true);
        setFitToHeight(true);
        setStyle("-fx-background: " + BG_DEEP + "; -fx-background-color: " + BG_DEEP + "; -fx-border-color: transparent; -fx-padding: 0;");
    }

    private void buildGrid(double currentWidth, double currentHeight) {
        if (currentWidth <= 0 || currentHeight <= 0) return;

        grassGrid.getChildren().clear();

        gridCols = (int) (currentWidth / tileSize);
        gridRows = (int) (currentHeight / tileSize);
        gridOffsetX = (currentWidth  - gridCols * tileSize) / 2.0;
        gridOffsetY = (currentHeight - gridRows * tileSize) / 2.0;

        Random random = new Random(1337);
        for (int r = 0; r < gridRows; r++) {
            for (int c = 0; c < gridCols; c++) {
                boolean hasTuft = random.nextDouble() < 0.20;
                grassGrid.add(createGrassTile(r, c, hasTuft), c, r);
            }
        }

        layoutBeds();
    }

    private void layoutBeds() {
        for (Node node : bedLayer.getChildren()) {
            if (node instanceof RaisedBedNode) {
                ((RaisedBedNode) node).clearPests();
            }
        }
        bedLayer.getChildren().clear();
        if (gridCols <= 0 || gridRows <= 0) return;

        int curCol = 1, curRow = 1, lineMaxRows = 0;

        for (int n = 0; n < bedCapacities.size(); n++) {
            int cap = bedCapacities.get(n);
            RaisedBedNode bed = new RaisedBedNode(cap, tileSize);
            int cols = bed.getCols(), rows = bed.getRows();

            if (curCol + cols + 1 > gridCols) {
                curCol = 1;
                curRow += lineMaxRows + 2;
                lineMaxRows = 0;
            }
            if (curRow + rows + 1 > gridRows) break;

            bed.setLayoutX(gridOffsetX + curCol * tileSize - bed.getSoilOffsetX());
            bed.setLayoutY(gridOffsetY + curRow * tileSize - bed.getSoilOffsetY());

            final int bedIdx = n;
            String bedName = "Bed " + (bedIdx + 1);

            Map<Integer, Integer> slots = plantTypes.get(bedIdx);
            int currentPlantCount = 0;
            if (slots != null) {
                for (Map.Entry<Integer, Integer> entry : slots.entrySet()) {
                    int type = entry.getValue();
                    if (type > 0) {
                        currentPlantCount++;
                        Image plantImg = getPlantImageByType(type);
                        if (plantImg != null && type <= PLANT_ASSETS.length) {
                            String name = PLANT_ASSETS[type - 1];
                            bed.setPlant(entry.getKey(), plantImg, name, 75, "Fruiting / Harvestable", 0.65, 0.95);
                        }
                    }
                }
            }

            if (bedIdx == 0 && slots != null) {
                if (slots.getOrDefault(0, 0) > 0) bed.addPest(0, PestType.CATERPILLAR);
                if (slots.getOrDefault(1, 0) > 0) bed.addPest(1, PestType.APHID);
                if (slots.getOrDefault(2, 0) > 0) bed.addPest(2, PestType.ROOT_FLY);
            }

            final int occupiedCount = currentPlantCount;

            // Slota basılınca BOŞSA popup açar
            bed.setOnSlotClicked(slot -> {
                int currentType = plantTypes.computeIfAbsent(bedIdx, k -> new HashMap<>()).getOrDefault(slot, 0);
                
                if (currentType == 0) {
                    if (slotClickCallback != null) {
                        slotClickCallback.onEmptySlotClicked(bedName, occupiedCount, cap, bedIdx, slot);
                    }
                } else if (plantSlotClickCallback != null) {
                    plantSlotClickCallback.onPlantSlotClicked(bedName, bedIdx, slot);
                }
            });

            bedLayer.getChildren().add(bed);

            curCol += cols + 2;
            lineMaxRows = Math.max(lineMaxRows, rows);
        }
    }

    private Image getPlantImageByType(int type) {
        return plantImages.get(type);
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