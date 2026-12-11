package vrscb;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.io.File;
import java.util.*;

public class PlantWikiView extends BorderPane {

    // ---------- PALET ----------
    private static final String BG = AppStyles.BG;
    private static final String BG_DEEP = AppStyles.BG_DEEP;
    private static final String SURFACE = AppStyles.SURFACE;
    private static final String SURFACE_2 = AppStyles.SURFACE_2;
    private static final String BORDER = AppStyles.BORDER;
    private static final String TEXT = AppStyles.TEXT;
    private static final String MUTED = AppStyles.MUTED;
    private static final String LIME = AppStyles.LIME;
    private static final String WATER = AppStyles.WATER;

    // Bitki veri modeli
    private static class PlantData {
        String name, fallbackEmoji, seed, seedling, vegetative, flowering, mature, yield;

        PlantData(String name, String fallbackEmoji, String seed, String seedling, String vegetative, String flowering, String mature, String yield) {
            this.name = name; //[cite: 14]
            this.fallbackEmoji = fallbackEmoji; //[cite: 14]
            this.seed = seed; //[cite: 14]
            this.seedling = seedling; //[cite: 14]
            this.vegetative = vegetative; //[cite: 14]
            this.flowering = flowering; //[cite: 14]
            this.mature = mature; //[cite: 14]
            this.yield = yield; //[cite: 14]
        }
    }

    // Kategoriye göre bitki listesi
    private final Map<String, List<PlantData>> categoryMap = new LinkedHashMap<>(); //[cite: 14]

    public PlantWikiView() {
        loadPlantData(); //[cite: 14]
        createUI(); //[cite: 14]
    }

    private void loadPlantData() {
        // PDF Tablosundaki tam veriler
        categoryMap.put("Fruiting", Arrays.asList(
            new PlantData("Tomato", "🍅", "0-5", "6-17", "18-42", "43-69", "70", "1.8 kg"), //[cite: 14]
            new PlantData("Pepper", "🌶", "0-5", "6-16", "17-39", "40-64", "65", "1.8 kg"), //[cite: 14]
            new PlantData("Cucumber", "🥒", "0-5", "6-15", "16-36", "37-59", "60", "1.0 kg (A)") //[cite: 14]
        ));

        categoryMap.put("Leafy", Arrays.asList(
            new PlantData("Lettuce", "🥬", "0-5", "6-10", "11-39", "—", "40", "0.3 kg (A)"), //[cite: 14]
            new PlantData("Spinach", "🍃", "0-5", "6-10", "11-39", "—", "40", "0.15 kg (A)"), //[cite: 14]
            new PlantData("Arugula", "🌿", "0-2", "3-8", "9-29", "—", "30", "0.1 kg (A)") //[cite: 14]
        ));

        categoryMap.put("Root", Arrays.asList(
            new PlantData("Carrot", "🥕", "0-5", "6-18", "19-69", "—", "70", "0.06 kg"), //[cite: 14]
            new PlantData("Radish", "🔴", "0-2", "3-6", "7-24", "—", "25", "0.05 kg (A)"), //[cite: 14]
            new PlantData("Beet", "🟣", "0-5", "6-14", "15-54", "—", "55", "0.14 kg") //[cite: 14]
        ));

        categoryMap.put("Legume", Arrays.asList(
            new PlantData("Bean", "🫛", "0-5", "6-12", "13-30", "31-49", "50", "0.11 kg"), //[cite: 14]
            new PlantData("Pea", "🟢", "0-5", "6-15", "16-36", "37-59", "60", "0.09 kg") //[cite: 14]
        ));

        categoryMap.put("Herb", Arrays.asList(
            new PlantData("Basil", "🌿", "0-5", "6-15", "16-59", "—", "60", "0.2 kg (A)"), //[cite: 14]
            new PlantData("Mint", "🌱", "0-5", "6-18", "19-69", "—", "70", "0.2 kg (A)"), //[cite: 14]
            new PlantData("Parsley", "☘", "0-5", "6-18", "19-69", "—", "70", "0.1 kg (A)") //[cite: 14]
        ));

        categoryMap.put("Brassica", Arrays.asList(
            new PlantData("Broccoli", "🥦", "0-5", "6-15", "16-36", "37-59", "60", "0.54 kg"), //[cite: 14]
            new PlantData("Cauliflower", "🤍", "0-5", "6-14", "15-33", "34-54", "55", "0.79 kg"), //[cite: 14]
            new PlantData("Cabbage", "🥬", "0-5", "6-16", "17-64", "—", "65", "0.9 kg") //[cite: 14]
        ));
    }

    private void createUI() {
        setStyle("-fx-background-color: " + BG_DEEP + ";"); //[cite: 14]
        setPadding(new Insets(24)); //[cite: 14]

        // --- Üst başlık ---
        Label title = new Label("Plant Encyclopedia"); //[cite: 14]
        title.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 22px; -fx-font-weight: bold;"); //[cite: 14]

        Label subtitle = new Label("Select a plant category to inspect species specifications and growth stages."); //[cite: 14]
        subtitle.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;"); //[cite: 14]

        VBox topBar = new VBox(2, title, subtitle); //[cite: 14]
        topBar.setPadding(new Insets(0, 0, 18, 0)); //[cite: 14]
        setTop(topBar); //[cite: 14]

        // --- Sol: Kategori Listesi (Classes) ---
        ListView<String> categoryList = new ListView<>(); //[cite: 14]
        categoryList.getItems().addAll(categoryMap.keySet()); //[cite: 14]
        categoryList.setPrefWidth(200); //[cite: 14]
        categoryList.setMinWidth(200); //[cite: 14]
        categoryList.setStyle("-fx-background-color: " + SURFACE + "; -fx-control-inner-background: " + SURFACE + "; " //[cite: 14]
            + "-fx-background-radius: 14px; -fx-border-color: " + BORDER + "; -fx-border-radius: 14px; "
            + "-fx-padding: 6; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");

        categoryList.setCellFactory(lv -> new ListCell<String>() {
            {
                selectedProperty().addListener((o, was, is) -> applyStyle()); //[cite: 14]
                hoverProperty().addListener((o, was, is) -> applyStyle()); //[cite: 14]
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty); //[cite: 14]
                setText(empty || item == null ? null : "🏷  " + item); //[cite: 14]
                applyStyle(); //[cite: 14]
            }

            private void applyStyle() {
                String base = "-fx-background-radius: 10px; -fx-padding: 12 16 12 16; -fx-font-size: 13px; -fx-font-weight: bold; -fx-cursor: hand; "; //[cite: 14]
                if (isEmpty()) {
                    setStyle("-fx-background-color: transparent;"); //[cite: 14]
                } else if (isSelected()) {
                    setStyle(base + "-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + ";"); //[cite: 14]
                } else if (isHover()) {
                    setStyle(base + "-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + TEXT + ";"); //[cite: 14]
                } else {
                    setStyle(base + "-fx-background-color: transparent; -fx-text-fill: " + TEXT + ";"); //[cite: 14]
                }
            }
        });

        // --- Sağ: Seçilen Kategorideki Bitkilerin Detay Kartları (Scrollable) ---
        VBox plantsContainer = new VBox(16); //[cite: 14]
        plantsContainer.setPadding(new Insets(0, 8, 0, 0)); //[cite: 14]

        ScrollPane scrollPane = new ScrollPane(plantsContainer); //[cite: 14]
        scrollPane.setFitToWidth(true); //[cite: 14]
        scrollPane.setStyle("-fx-background: " + BG_DEEP + "; -fx-background-color: " + BG_DEEP + "; -fx-border-color: transparent;"); //[cite: 14]
        HBox.setHgrow(scrollPane, Priority.ALWAYS); //[cite: 14]

        // Kategori seçilince sağ tarafı güncelle
        categoryList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selectedCategory) -> {
            if (selectedCategory == null) return; //[cite: 14]
            plantsContainer.getChildren().clear(); //[cite: 14]

            List<PlantData> plantList = categoryMap.get(selectedCategory); //[cite: 14]
            for (PlantData p : plantList) {
                plantsContainer.getChildren().add(createPlantDetailCard(p, selectedCategory)); //[cite: 14]
            }
        });

        categoryList.getSelectionModel().selectFirst(); //[cite: 14]

        HBox content = new HBox(18, categoryList, scrollPane); //[cite: 14]
        setCenter(content); //[cite: 14]
    }

    // Her bir bitki için alt alta açılan detay kartı
    private VBox createPlantDetailCard(PlantData p, String category) {
        VBox card = new VBox(14); //[cite: 14]
        card.setPadding(new Insets(18)); //[cite: 14]
        card.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 14px; " //[cite: 14]
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px;");

        // Sol üst ikon/logo düğümü (PNG İkon yoksa Emoji Düşer)
        Node iconNode = getPlantIconNode(p.name, p.fallbackEmoji);

        Label nameLabel = new Label(p.name); //[cite: 14]
        nameLabel.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 18px; -fx-font-weight: bold;"); //[cite: 14]

        Label categoryBadge = new Label(category); //[cite: 14]
        categoryBadge.setStyle("-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + LIME + "; " //[cite: 14]
            + "-fx-background-radius: 8px; -fx-padding: 2 8 2 8; -fx-font-size: 11px; -fx-font-weight: bold;");

        HBox titleBox = new HBox(8, nameLabel, categoryBadge); //[cite: 14]
        titleBox.setAlignment(Pos.CENTER_LEFT); //[cite: 14]

        VBox headerInfo = new VBox(2, titleBox); //[cite: 14]

        Region sp = new Region(); //[cite: 14]
        HBox.setHgrow(sp, Priority.ALWAYS); //[cite: 14]

        Label yieldLabel = new Label("Yield: " + p.yield); //[cite: 14]
        yieldLabel.setStyle("-fx-text-fill: " + LIME + "; -fx-font-size: 13px; -fx-font-weight: bold;"); //[cite: 14]

        Label matureLabel = new Label("Mature: Day " + p.mature); //[cite: 14]
        matureLabel.setStyle("-fx-text-fill: " + WATER + "; -fx-font-size: 13px; -fx-font-weight: bold;"); //[cite: 14]

        VBox rightStats = new VBox(2, yieldLabel, matureLabel); //[cite: 14]
        rightStats.setAlignment(Pos.TOP_RIGHT); //[cite: 14]

        HBox topRow = new HBox(12, iconNode, headerInfo, sp, rightStats); //[cite: 14]
        topRow.setAlignment(Pos.CENTER_LEFT); //[cite: 14]

        // Aşamalar Grid / HBox
        HBox stagesRow = new HBox(8); //[cite: 14]
        stagesRow.getChildren().addAll(
            createStageTile("Seed", p.seed + " d"), //[cite: 14]
            createStageTile("Seedling", p.seedling + " d"), //[cite: 14]
            createStageTile("Vegetative", p.vegetative + " d"), //[cite: 14]
            createStageTile("Flowering", p.flowering.equals("—") ? "—" : p.flowering + " d") //[cite: 14]
        );

        card.getChildren().addAll(topRow, stagesRow); //[cite: 14]
        return card;
    }

    /**
     * assets/bitkiadı_icon.png varlığını kontrol eder, bulunursa ImageView döner.
     */
    private Node getPlantIconNode(String plantName, String fallbackEmoji) {
        String iconFileName = plantName.toLowerCase() + "_icon.png";
        File iconFile = new File("assets/" + iconFileName);

        if (iconFile.exists()) {
            try {
                Image img = new Image(iconFile.toURI().toString());
                ImageView iv = new ImageView(img);
                iv.setFitWidth(36);
                iv.setFitHeight(36);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);
                return iv;
            } catch (Exception e) {
                System.out.println("İkon yüklenirken hata oluştu: " + iconFileName);
            }
        }

        // İkon dosyası yoksa varsayılan emojiyi kullanır
        Label emojiLabel = new Label(fallbackEmoji);
        emojiLabel.setStyle("-fx-font-size: 28px;");
        return emojiLabel;
    }

    private VBox createStageTile(String stageName, String days) {
        Label name = new Label(stageName); //[cite: 14]
        name.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 10px; -fx-font-weight: bold;"); //[cite: 14]

        Label val = new Label(days); //[cite: 14]
        val.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 12px; -fx-font-weight: bold;"); //[cite: 14]

        VBox tile = new VBox(3, name, val); //[cite: 14]
        tile.setPadding(new Insets(8, 12, 8, 12)); //[cite: 14]
        tile.setStyle("-fx-background-color: " + BG + "; -fx-background-radius: 8px; -fx-border-color: " + BORDER + "; -fx-border-radius: 8px;"); //[cite: 14]
        HBox.setHgrow(tile, Priority.ALWAYS); //[cite: 14]
        return tile;
    }
}