package vrscb.views;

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
        String name, fallbackEmoji, iconAsset, description, seed, seedling, vegetative, flowering, mature, yield;

        PlantData(String name, String fallbackEmoji, String description, String seed, String seedling, String vegetative, String flowering, String mature, String yield) {
            this.name = name; //[cite: 14]
            this.fallbackEmoji = fallbackEmoji; //[cite: 14]
            this.iconAsset = name.toLowerCase(Locale.ROOT) + "_icon.png";
            this.description = description;
            this.seed = seed; //[cite: 14]
            this.seedling = seedling; //[cite: 14]
            this.vegetative = vegetative; //[cite: 14]
            this.flowering = flowering; //[cite: 14]
            this.mature = mature; //[cite: 14]
            this.yield = yield; //[cite: 14]
        }
    }

    private static class PestData {
        String name, iconAsset, description, targets;

        PestData(String name, String iconAsset, String description, String targets) {
            this.name = name;
            this.iconAsset = iconAsset;
            this.description = description;
            this.targets = targets;
        }
    }

    // Kategoriye göre bitki listesi
    private final Map<String, List<PlantData>> categoryMap = new LinkedHashMap<>(); //[cite: 14]
    private final List<PestData> pestData = Arrays.asList(
        new PestData("Aphid", "pest_aphid_0.png", "Sap-feeding insects that gather on young growth and can weaken plants.", "Fruiting, Legume"),
        new PestData("Caterpillar", "pest_caterpillar_0.png", "Leaf-chewing larvae that leave holes and missing sections in foliage.", "Brassica, Leafy"),
        new PestData("Root fly", "pest_root_fly_0.png", "Larvae feed on roots below the soil, damaging the root system and reducing plant vigor.", "Root, Herb")
    );

    public PlantWikiView() {
        loadPlantData(); //[cite: 14]
        createUI(); //[cite: 14]
    }

    private void loadPlantData() {
        // PDF Tablosundaki tam veriler
        categoryMap.put("Fruiting", Arrays.asList(
            new PlantData("Tomato", "🍅", "A sun-loving favorite that rewards warm days with juicy, bright-red fruit.", "0-5", "6-17", "18-42", "43-69", "70", "1.8 kg"), //[cite: 14]
            new PlantData("Pepper", "🌶", "Colorful and full of character, peppers bring a crisp bite that can be sweet or pleasantly spicy.", "0-5", "6-16", "17-39", "40-64", "65", "1.8 kg"), //[cite: 14]
            new PlantData("Cucumber", "🥒", "A cheerful climbing vine that grows cool, refreshing fruit through the warm season.", "0-5", "6-15", "16-36", "37-59", "60", "1.0 kg (A)") //[cite: 14]
        ));

        categoryMap.put("Leafy", Arrays.asList(
            new PlantData("Lettuce", "🥬", "A quick-growing leafy green that brings a fresh, crisp crunch to the garden.", "0-5", "6-10", "11-39", "—", "40", "0.3 kg (A)"), //[cite: 14]
            new PlantData("Spinach", "🍃", "Tender, deep-green leaves that thrive in cooler weather and are ready for a quick harvest.", "0-5", "6-10", "11-39", "—", "40", "0.15 kg (A)"), //[cite: 14]
            new PlantData("Arugula", "🌿", "Peppery little leaves add a lively bite to salads and grow into a harvest in no time.", "0-2", "3-8", "9-29", "—", "30", "0.1 kg (A)") //[cite: 14]
        ));

        categoryMap.put("Root", Arrays.asList(
            new PlantData("Carrot", "🥕", "A sweet underground treasure with feathery tops and a satisfying garden crunch.", "0-5", "6-18", "19-69", "—", "70", "0.06 kg"), //[cite: 14]
            new PlantData("Radish", "🔴", "One of the garden's speediest rewards: crisp, colorful roots with a bright little bite.", "0-2", "3-6", "7-24", "—", "25", "0.05 kg (A)"), //[cite: 14]
            new PlantData("Beet", "🟣", "A jewel-toned root with earthy sweetness and leafy greens that make the plant extra generous.", "0-5", "6-14", "15-54", "—", "55", "0.14 kg") //[cite: 14]
        ));

        categoryMap.put("Legume", Arrays.asList(
            new PlantData("Bean", "🫛", "A sunny-season favorite that turns climbing vines into crisp, satisfying pods.", "0-5", "6-12", "13-30", "31-49", "50", "0.11 kg"), //[cite: 14]
            new PlantData("Pea", "🟢", "Delicate tendrils reach for the sun before producing sweet pods to pick fresh.", "0-5", "6-15", "16-36", "37-59", "60", "0.09 kg") //[cite: 14]
        ));

        categoryMap.put("Herb", Arrays.asList(
            new PlantData("Basil", "🌿", "Fragrant, sun-loving leaves fill the garden with a fresh, summery aroma.", "0-5", "6-15", "16-59", "—", "60", "0.2 kg (A)"), //[cite: 14]
            new PlantData("Mint", "🌱", "A lively herb with bright leaves and a wonderfully cool, refreshing scent.", "0-5", "6-18", "19-69", "—", "70", "0.2 kg (A)"), //[cite: 14]
            new PlantData("Parsley", "☘", "A cheerful leafy herb that adds fresh color and a clean, garden-picked flavor.", "0-5", "6-18", "19-69", "—", "70", "0.1 kg (A)") //[cite: 14]
        ));

        categoryMap.put("Brassica", Arrays.asList(
            new PlantData("Broccoli", "🥦", "A sturdy cool-season favorite that grows a crown of crisp, deep-green florets.", "0-5", "6-15", "16-36", "37-59", "60", "0.54 kg"), //[cite: 14]
            new PlantData("Cauliflower", "🤍", "A gentle garden classic with a creamy head tucked beneath protective leaves.", "0-5", "6-14", "15-33", "34-54", "55", "0.79 kg"), //[cite: 14]
            new PlantData("Cabbage", "🥬", "Layer upon layer of crisp leaves comes together to form a satisfying garden head.", "0-5", "6-16", "17-64", "—", "65", "0.9 kg") //[cite: 14]
        ));
    }

    private void createUI() {
        setStyle("-fx-background-color: " + BG_DEEP + ";"); //[cite: 14]
        setPadding(new Insets(24)); //[cite: 14]

        // --- Üst başlık ---
        Label title = new Label("Wiki"); //[cite: 14]
        title.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 22px; -fx-font-weight: bold;"); //[cite: 14]

        Label subtitle = new Label("Explore crops, growth stages, and common garden pests."); //[cite: 14]
        subtitle.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;"); //[cite: 14]

        VBox topBar = new VBox(2, title, subtitle); //[cite: 14]
        topBar.setPadding(new Insets(0, 0, 18, 0)); //[cite: 14]
        setTop(topBar); //[cite: 14]

        ToggleGroup sectionGroup = new ToggleGroup();
        ToggleButton plantsTab = new ToggleButton("Plants");
        ToggleButton pestsTab = new ToggleButton("Pests");
        plantsTab.setToggleGroup(sectionGroup);
        pestsTab.setToggleGroup(sectionGroup);
        plantsTab.setSelected(true);
        plantsTab.setMaxWidth(Double.MAX_VALUE);
        pestsTab.setMaxWidth(Double.MAX_VALUE);

        String tabBase = "-fx-background-radius: 8px; -fx-padding: 10 12; -fx-font-size: 12px; "
            + "-fx-font-weight: bold; -fx-cursor: hand;";
        String tabNormal = tabBase + "-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + MUTED + ";";
        String tabSelected = tabBase + "-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + ";";
        Runnable updateSectionTabStyles = () -> {
            plantsTab.setStyle(plantsTab.isSelected() ? tabSelected : tabNormal);
            pestsTab.setStyle(pestsTab.isSelected() ? tabSelected : tabNormal);
        };
        sectionGroup.selectedToggleProperty().addListener((obs, oldValue, newValue) -> updateSectionTabStyles.run());
        updateSectionTabStyles.run();

        HBox sectionTabs = new HBox(8, plantsTab, pestsTab);
        HBox.setHgrow(plantsTab, Priority.ALWAYS);
        HBox.setHgrow(pestsTab, Priority.ALWAYS);

        // --- Sol: Bitki veya zararlı türleri ---
        ListView<String> categoryList = new ListView<>(); //[cite: 14]
        categoryList.getItems().addAll(categoryMap.keySet());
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
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (pestsTab.isSelected()) {
                    PestData pest = findPest(item);
                    setText(item);
                    setGraphic(pest == null ? null : getPestIconNode(pest.iconAsset, 28));
                } else {
                    setText(item);
                    setGraphic(getCategoryIconNode(item, 28));
                }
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

        // Seçili bitki veya zararlının detaylarını göster.
        categoryList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selectedCategory) -> {
            plantsContainer.getChildren().clear(); //[cite: 14]
            if (selectedCategory == null) return;

            if (pestsTab.isSelected()) {
                PestData pest = findPest(selectedCategory);
                if (pest != null) plantsContainer.getChildren().add(createPestDetailCard(pest));
                return;
            }

            List<PlantData> plants = categoryMap.get(selectedCategory);
            if (plants != null) {
                for (PlantData plant : plants) {
                    plantsContainer.getChildren().add(createPlantDetailCard(plant, selectedCategory));
                }
            }
        });

        plantsTab.setOnAction(e -> {
            categoryList.getItems().setAll(categoryMap.keySet());
            categoryList.getSelectionModel().selectFirst();
        });
        pestsTab.setOnAction(e -> {
            List<String> pestNames = new ArrayList<>();
            for (PestData pest : pestData) pestNames.add(pest.name);
            categoryList.getItems().setAll(pestNames);
            categoryList.getSelectionModel().selectFirst();
        });

        categoryList.getSelectionModel().selectFirst(); //[cite: 14]

        VBox categoryPanel = new VBox(10, sectionTabs, categoryList);
        categoryPanel.setPrefWidth(200);
        categoryPanel.setMinWidth(200);
        VBox.setVgrow(categoryList, Priority.ALWAYS);

        HBox content = new HBox(18, categoryPanel, scrollPane); //[cite: 14]
        setCenter(content); //[cite: 14]
    }

    // Her bir bitki için alt alta açılan detay kartı
    private VBox createPlantDetailCard(PlantData p, String category) {
        VBox card = new VBox(14); //[cite: 14]
        card.setPadding(new Insets(18)); //[cite: 14]
        card.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 14px; " //[cite: 14]
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px;");

        // Sol üst ikon/logo düğümü (PNG İkon yoksa Emoji Düşer)
        Node iconNode = getPlantIconNode(p.iconAsset, p.fallbackEmoji, 48);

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

        Label description = new Label(p.description);
        description.setWrapText(true);
        description.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 13px;");

        // Aşamalar Grid / HBox
        HBox stagesRow = new HBox(8); //[cite: 14]
        stagesRow.getChildren().addAll(
            createStageTile("Seed", p.seed + " d"), //[cite: 14]
            createStageTile("Seedling", p.seedling + " d"), //[cite: 14]
            createStageTile("Vegetative", p.vegetative + " d"), //[cite: 14]
            createStageTile("Flowering", p.flowering.equals("—") ? "—" : p.flowering + " d") //[cite: 14]
        );

        card.getChildren().addAll(topRow, description, stagesRow); //[cite: 14]
        return card;
    }

    private VBox createPestDetailCard(PestData pest) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px;");

        Node icon = getPestIconNode(pest.iconAsset, 44);

        Label name = new Label(pest.name);
        name.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 18px; -fx-font-weight: bold;");

        HBox heading = new HBox(10, icon, name);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(pest.description);
        description.setWrapText(true);
        description.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 13px;");

        Label targets = new Label("Affects: " + pest.targets);
        targets.setStyle("-fx-text-fill: " + LIME + "; -fx-font-size: 12px; -fx-font-weight: bold;");

        card.getChildren().addAll(heading, description, targets);
        return card;
    }

    private Node getPestIconNode(String iconAsset, double size) {
        File iconFile = AppAsset.resolve("assets/" + iconAsset);
        if (!iconFile.isFile()) {
            throw new IllegalStateException("Pest icon not found: " + iconFile.getAbsolutePath());
        }

        Image image = new Image(iconFile.toURI().toString());
        if (image.isError()) {
            throw new IllegalStateException("Unable to load pest icon: " + iconFile.getAbsolutePath(), image.getException());
        }

        ImageView icon = new ImageView(image);
        icon.setFitWidth(size);
        icon.setFitHeight(size);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        return icon;
    }

    private PestData findPest(String name) {
        for (PestData pest : pestData) {
            if (pest.name.equals(name)) return pest;
        }
        return null;
    }

    private Node getCategoryIconNode(String category, double size) {
        String iconAsset = category.toLowerCase(Locale.ROOT) + "_icon.png";
        File iconFile = AppAsset.resolve("assets/" + iconAsset);
        if (!iconFile.isFile()) {
            throw new IllegalStateException("Plant category icon not found: " + iconFile.getAbsolutePath());
        }

        Image image = new Image(iconFile.toURI().toString());
        if (image.isError()) {
            throw new IllegalStateException("Unable to load plant category icon: " + iconFile.getAbsolutePath(), image.getException());
        }

        ImageView icon = new ImageView(image);
        icon.setFitWidth(size);
        icon.setFitHeight(size);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        return icon;
    }

    /**
     * Loads a plant-specific icon from assets, falling back to its emoji when absent.
     */
    private Node getPlantIconNode(String iconAsset, String fallbackEmoji, double size) {
        File iconFile = AppAsset.resolve("assets/" + iconAsset);

        if (iconFile.isFile()) {
            Image image = new Image(iconFile.toURI().toString());
            if (image.isError()) {
                throw new IllegalStateException("Unable to load plant icon: " + iconFile.getAbsolutePath(), image.getException());
            }

            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(size);
            imageView.setFitHeight(size);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            return imageView;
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