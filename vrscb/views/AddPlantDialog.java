package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddPlantDialog extends VBox {

    // ---------- PALET ----------
    private static final String BG = AppStyles.BG;
    private static final String SURFACE = AppStyles.SURFACE;
    private static final String BORDER = AppStyles.BORDER;
    private static final String TEXT = AppStyles.TEXT;
    private static final String MUTED = AppStyles.MUTED;
    private static final String LIME = AppStyles.LIME;

    // Colours of the warning box
    private static final String ERR_BG = AppStyles.ERROR_BG;
    private static final String ERR_BORDER = AppStyles.ERROR_BORDER;
    private static final String ERR_TEXT = AppStyles.ERROR_TEXT;

    private String selectedPlant = null;
    private Button currentlySelectedBtn = null;
    private Label titleLabel;
    private Label warningLabel;
    private Button plantBtn;
    private final List<List<Button>> plantRows = new ArrayList<>();

    // Emojiler (PNG ikon bulunamazsa fallback)
    private static final Map<String, String> EMOJI_MAP = new HashMap<>();
    static {
        EMOJI_MAP.put("Tomato", "🍅");
        EMOJI_MAP.put("Pepper", "🌶");
        EMOJI_MAP.put("Cucumber", "🥒");
        EMOJI_MAP.put("Lettuce", "🥬");
        EMOJI_MAP.put("Spinach", "🍃");
        EMOJI_MAP.put("Arugula", "🌿");
        EMOJI_MAP.put("Carrot", "🥕");
        EMOJI_MAP.put("Radish", "🔴");
        EMOJI_MAP.put("Beet", "🟣");
        EMOJI_MAP.put("Bean", "🫛");
        EMOJI_MAP.put("Pea", "🟢");
        EMOJI_MAP.put("Basil", "🌿");
        EMOJI_MAP.put("Mint", "🌱");
        EMOJI_MAP.put("Parsley", "☘");
        EMOJI_MAP.put("Broccoli", "🥦");
        EMOJI_MAP.put("Cauliflower", "🤍");
        EMOJI_MAP.put("Cabbage", "🥬");
    }

    public AddPlantDialog(Runnable onCancel, java.util.function.Consumer<String> onPlant) {
        // Fixed width; the height fits the content
        setPrefWidth(500);
        setMaxWidth(500);
        setMinWidth(500);
        
        // Stops the StackPane/VBox from stretching the height
        setMaxHeight(Region.USE_PREF_SIZE);

        setStyle("-fx-background-color: " + BG + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px; -fx-border-width: 1.5px; "
            + "-fx-effect: " + AppStyles.DIALOG_SHADOW + ";");

        // --- Header ---
        HBox header = new HBox();
        header.setPadding(new Insets(10, 18, 10, 18));
        header.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 12px 12px 0 0; "
            + "-fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");
        
        titleLabel = new Label("Add plant to Bed");
        titleLabel.setTextFill(Color.web(TEXT));
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        header.getChildren().add(titleLabel);

        // --- Content (categories) ---
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(6);
        grid.setPadding(new Insets(12, 18, 10, 18));

        addCategoryRow(grid, 0, "Fruiting", new String[]{"Tomato", "Pepper", "Cucumber"});
        addCategoryRow(grid, 1, "Leafy", new String[]{"Lettuce", "Spinach", "Arugula"});
        addCategoryRow(grid, 2, "Root", new String[]{"Carrot", "Radish", "Beet"});
        addCategoryRow(grid, 3, "Legume", new String[]{"Bean", "Pea"});
        addCategoryRow(grid, 4, "Herb", new String[]{"Basil", "Mint", "Parsley"});
        addCategoryRow(grid, 5, "Brassica", new String[]{"Broccoli", "Cauliflower", "Cabbage"});

        // --- Red warning box ---
        warningLabel = new Label();
        warningLabel.setWrapText(true);
        warningLabel.setMaxWidth(Double.MAX_VALUE);
        warningLabel.setPadding(new Insets(8, 12, 8, 12));
        warningLabel.setStyle("-fx-background-color: " + ERR_BG + "; -fx-text-fill: " + ERR_TEXT + "; "
            + "-fx-border-color: " + ERR_BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; "
            + "-fx-font-size: 11px; -fx-font-weight: bold;");
        
        VBox.setMargin(warningLabel, new Insets(2, 18, 6, 18));
        warningLabel.setVisible(false);
        warningLabel.setManaged(false);

        // --- Action buttons ---
        HBox actions = new HBox(10);
        actions.setPadding(new Insets(10, 18, 12, 18));
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setStyle("-fx-border-color: " + BORDER + "; -fx-border-width: 1 0 0 0;");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setPrefSize(84, 30);
        cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> onCancel.run());

        plantBtn = new Button("Plant");
        plantBtn.setPrefSize(84, 30);
        plantBtn.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
            + "-fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
        plantBtn.setOnAction(e -> {
            if (selectedPlant != null && !plantBtn.isDisabled()) {
                onPlant.accept(selectedPlant);
            }
        });

        actions.getChildren().addAll(cancelBtn, plantBtn);
        KeyboardNavigation.installLinear(actions, KeyCode.LEFT, KeyCode.RIGHT);
        KeyboardNavigation.setDefaultButton(plantBtn, true);

        getChildren().addAll(header, grid, warningLabel, actions);
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            Button focusedPlant = getFocusedPlantButton();
            if (focusedPlant == null) {
                return;
            }
            if (event.getCode() == KeyCode.ENTER && focusedPlant == currentlySelectedBtn
                && !plantBtn.isDisabled()) {
                plantBtn.fire();
                event.consume();
            } else if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.RIGHT
                || event.getCode() == KeyCode.UP || event.getCode() == KeyCode.DOWN) {
                movePlantFocus(focusedPlant, event.getCode());
                event.consume();
            }
        });
    }

    public void setBedInfo(String bedName, int current, int capacity) {
        titleLabel.setText("Add plant to " + bedName + " (" + current + "/" + capacity + ")");

        if (current >= capacity) {
            warningLabel.setText(bedName + " is full (" + current + "/" + capacity + "). Remove a plant or choose another bed.");
            warningLabel.setVisible(true);
            warningLabel.setManaged(true);

            plantBtn.setDisable(true);
            plantBtn.setOpacity(0.4);
        } else {
            warningLabel.setVisible(false);
            warningLabel.setManaged(false);

            plantBtn.setDisable(false);
            plantBtn.setOpacity(1.0);
        }
    }

    public void focusSelectedPlant() {
        if (currentlySelectedBtn != null) {
            currentlySelectedBtn.requestFocus();
        }
    }

    private void addCategoryRow(GridPane grid, int row, String category, String[] plants) {
        Label catLabel = new Label(category);
        catLabel.setFont(Font.font("System", FontWeight.BOLD, 11));
        catLabel.setTextFill(Color.web(MUTED));
        catLabel.setPrefWidth(58);
        grid.add(catLabel, 0, row);

        HBox pillsBox = new HBox(5);
        List<Button> rowButtons = new ArrayList<>();
        for (String plant : plants) {
            Button pill = new Button(plant);
            pill.setGraphic(getPlantIconNode(plant));
            
            unselectPillStyle(pill);

            if (plant.equals("Tomato")) {
                selectPill(pill, plant);
            }

            pill.setOnAction(e -> selectPill(pill, plant));
            pillsBox.getChildren().add(pill);
            rowButtons.add(pill);
        }
        plantRows.add(rowButtons);
        grid.add(pillsBox, 1, row);
    }

    private Button getFocusedPlantButton() {
        for (List<Button> row : plantRows) {
            for (Button button : row) {
                if (button.isFocused()) {
                    return button;
                }
            }
        }
        return null;
    }

    private void movePlantFocus(Button focusedPlant, KeyCode direction) {
        int rowIndex = -1;
        int columnIndex = -1;
        for (int row = 0; row < plantRows.size(); row++) {
            int column = plantRows.get(row).indexOf(focusedPlant);
            if (column >= 0) {
                rowIndex = row;
                columnIndex = column;
                break;
            }
        }
        if (rowIndex < 0) {
            return;
        }

        int targetRow = rowIndex;
        int targetColumn = columnIndex;
        switch (direction) {
            case LEFT -> targetColumn--;
            case RIGHT -> targetColumn++;
            case UP -> {
                targetRow--;
                if (targetRow >= 0) {
                    targetColumn = Math.min(targetColumn, plantRows.get(targetRow).size() - 1);
                }
            }
            case DOWN -> {
                targetRow++;
                if (targetRow < plantRows.size()) {
                    targetColumn = Math.min(targetColumn, plantRows.get(targetRow).size() - 1);
                }
            }
            default -> {
                return;
            }
        }

        if (targetRow < 0 || targetRow >= plantRows.size()
            || targetColumn < 0 || targetColumn >= plantRows.get(targetRow).size()) {
            return;
        }
        Button target = plantRows.get(targetRow).get(targetColumn);
        selectPill(target, target.getText());
        target.requestFocus();
    }

    private void selectPill(Button pill, String plant) {
        if (currentlySelectedBtn != null) {
            unselectPillStyle(currentlySelectedBtn);
        }
        currentlySelectedBtn = pill;
        selectedPlant = plant;
        
        pill.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
            + "-fx-border-color: " + LIME + "; -fx-border-radius: 14px; -fx-background-radius: 14px; "
            + "-fx-padding: 3 10 3 8; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    private void unselectPillStyle(Button pill) {
        pill.setStyle("-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px; -fx-background-radius: 14px; "
            + "-fx-padding: 3 10 3 8; -fx-cursor: hand;");
    }

    private Node getPlantIconNode(String plantName) {
        String iconFileName = plantName.toLowerCase() + "_icon.png";
        File iconFile = AppAsset.resolve("assets/" + iconFileName);

        if (iconFile.exists()) {
            try {
                Image img = new Image(iconFile.toURI().toString());
                ImageView iv = new ImageView(img);
                iv.setFitWidth(15);
                iv.setFitHeight(15);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);
                return iv;
            } catch (Exception e) {
                System.out.println("Could not load the dialog icon: " + iconFileName);
            }
        }

        Label emoji = new Label(EMOJI_MAP.getOrDefault(plantName, "🌱"));
        emoji.setStyle("-fx-font-size: 11px;");
        return emoji;
    }
}