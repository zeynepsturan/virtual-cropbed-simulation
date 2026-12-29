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

import vrscb.model.Category;
import vrscb.model.Config;
import vrscb.model.Percent;
import vrscb.model.PestType;
import vrscb.model.Species;

public class PlantWikiView extends BorderPane {

    // ---------- Colours ----------
    private static final String BG = AppStyles.BG;
    private static final String BG_DEEP = AppStyles.BG_DEEP;
    private static final String SURFACE = AppStyles.SURFACE;
    private static final String SURFACE_2 = AppStyles.SURFACE_2;
    private static final String BORDER = AppStyles.BORDER;
    private static final String TEXT = AppStyles.TEXT;
    private static final String MUTED = AppStyles.MUTED;
    private static final String LIME = AppStyles.LIME;
    private static final String WATER = AppStyles.WATER;

    /**
     * One plant in the wiki. Only the picture and the text are written here; the stage days,
     * the yield and the category come from Config (Table 3-1), so they are kept in one place (NFR-12).
     */
    private static class PlantData {
        final Species species;
        final String name, fallbackEmoji, iconAsset, description, seed, seedling, vegetative, flowering, mature, yield;

        PlantData(Species species, String fallbackEmoji, String description) {
            Config.SpeciesData data = Config.species(species);
            this.species = species;
            this.name = species.getDisplayName();
            this.fallbackEmoji = fallbackEmoji;
            this.iconAsset = name.toLowerCase(Locale.ROOT) + "_icon.png";
            this.description = description;
            this.seed = "0-" + data.seedEnd();
            this.seedling = (data.seedEnd() + 1) + "-" + data.seedlingEnd();
            this.vegetative = (data.seedlingEnd() + 1) + "-" + data.vegetativeEnd();
            this.flowering = data.hasFlowering() ? (data.vegetativeEnd() + 1) + "-" + data.floweringEnd() : "—";
            this.mature = String.valueOf(data.matureFrom());
            this.yield = new java.math.BigDecimal(String.valueOf(data.expectedYieldKg())).stripTrailingZeros()
                .toPlainString() + " kg";
        }
    }

    /** One pest in the wiki. The name and the attacked categories come from PestType (FR-23). */
    private static class PestData {
        final String name, iconAsset, description, targets;

        PestData(PestType type, String iconAsset, String description) {
            this.name = type.getDisplayName();
            this.iconAsset = iconAsset;
            this.description = description;
            List<String> categories = new ArrayList<>();
            for (Category category : Category.values()) {
                if (type.attacks(category)) categories.add(category.getDisplayName());
            }
            this.targets = String.join(", ", categories);
        }
    }

    // Plants grouped by category
    private final Map<String, List<PlantData>> categoryMap = new LinkedHashMap<>();
    private ToggleButton plantsTab;
    private ToggleButton pestsTab;
    private Runnable onReturnToMainNavigation = () -> { };
    private final List<PestData> pestData = Arrays.asList(
        new PestData(PestType.APHID, "pest_aphid_0.png", "Sap-feeding insects that gather on young growth and can weaken plants."),
        new PestData(PestType.CATERPILLAR, "pest_caterpillar_0.png", "Leaf-chewing larvae that leave holes and missing sections in foliage."),
        new PestData(PestType.ROOT_FLY, "pest_root_fly_0.png", "Larvae feed on roots below the soil, damaging the root system and reducing plant vigor.")
    );

    public PlantWikiView() {
        loadPlantData();
        createUI();
    }

    private void loadPlantData() {
        List<PlantData> plants = Arrays.asList(
            new PlantData(Species.TOMATO, "🍅", "A sun-loving favorite that rewards warm days with juicy, bright-red fruit."),
            new PlantData(Species.PEPPER, "🌶", "Colorful and full of character, peppers bring a crisp bite that can be sweet or pleasantly spicy."),
            new PlantData(Species.CUCUMBER, "🥒", "A cheerful climbing vine that grows cool, refreshing fruit through the warm season."),
            new PlantData(Species.LETTUCE, "🥬", "A quick-growing leafy green that brings a fresh, crisp crunch to the garden."),
            new PlantData(Species.SPINACH, "🍃", "Tender, deep-green leaves that thrive in cooler weather and are ready for a quick harvest."),
            new PlantData(Species.ARUGULA, "🌿", "Peppery little leaves add a lively bite to salads and grow into a harvest in no time."),
            new PlantData(Species.CARROT, "🥕", "A sweet underground treasure with feathery tops and a satisfying garden crunch."),
            new PlantData(Species.RADISH, "🔴", "One of the garden's speediest rewards: crisp, colorful roots with a bright little bite."),
            new PlantData(Species.BEET, "🟣", "A jewel-toned root with earthy sweetness and leafy greens that make the plant extra generous."),
            new PlantData(Species.BEAN, "🫛", "A sunny-season favorite that turns climbing vines into crisp, satisfying pods."),
            new PlantData(Species.PEA, "🟢", "Delicate tendrils reach for the sun before producing sweet pods to pick fresh."),
            new PlantData(Species.BASIL, "🌿", "Fragrant, sun-loving leaves fill the garden with a fresh, summery aroma."),
            new PlantData(Species.MINT, "🌱", "A lively herb with bright leaves and a wonderfully cool, refreshing scent."),
            new PlantData(Species.PARSLEY, "☘", "A cheerful leafy herb that adds fresh color and a clean, garden-picked flavor."),
            new PlantData(Species.BROCCOLI, "🥦", "A sturdy cool-season favorite that grows a crown of crisp, deep-green florets."),
            new PlantData(Species.CAULIFLOWER, "🤍", "A gentle garden classic with a creamy head tucked beneath protective leaves."),
            new PlantData(Species.CABBAGE, "🥬", "Layer upon layer of crisp leaves comes together to form a satisfying garden head.")
        );
        // The categories in the order of Table 3-2, each with its plants.
        for (Category category : Category.values()) {
            List<PlantData> inCategory = new ArrayList<>();
            for (PlantData plant : plants) {
                if (Config.species(plant.species).category() == category) inCategory.add(plant);
            }
            categoryMap.put(category.getDisplayName(), inCategory);
        }
    }

    private void createUI() {
        setStyle("-fx-background-color: " + BG_DEEP + ";");
        setPadding(new Insets(24));

        // --- Header ---
        Label title = new Label("Wiki");
        title.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label subtitle = new Label("Explore crops, growth stages, and common garden pests.");
        subtitle.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");

        VBox topBar = new VBox(2, title, subtitle);
        topBar.setPadding(new Insets(0, 0, 18, 0));
        setTop(topBar);

        ToggleGroup sectionGroup = new ToggleGroup();
        plantsTab = new ToggleButton("Plants");
        pestsTab = new ToggleButton("Pests");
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
        KeyboardNavigation.installFocusIndicator(plantsTab);
        KeyboardNavigation.installFocusIndicator(pestsTab);
        KeyboardNavigation.installLinear(sectionTabs, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);
        sectionTabs.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.UP) {
                onReturnToMainNavigation.run();
                event.consume();
            }
        });
        HBox.setHgrow(plantsTab, Priority.ALWAYS);
        HBox.setHgrow(pestsTab, Priority.ALWAYS);

        // --- Left: plant categories and pest types ---
        ListView<String> categoryList = new ListView<>();
        categoryList.getItems().addAll(categoryMap.keySet());
        categoryList.setPrefWidth(200);
        categoryList.setMinWidth(200);
        categoryList.setStyle("-fx-background-color: " + SURFACE + "; -fx-control-inner-background: " + SURFACE + "; "
            + "-fx-background-radius: 14px; -fx-border-color: " + BORDER + "; -fx-border-radius: 14px; "
            + "-fx-padding: 6; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        KeyboardNavigation.installFocusIndicator(categoryList);

        categoryList.setCellFactory(lv -> new ListCell<String>() {
            {
                selectedProperty().addListener((o, was, is) -> applyStyle());
                hoverProperty().addListener((o, was, is) -> applyStyle());
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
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
                applyStyle();
            }

            private void applyStyle() {
                String base = "-fx-background-radius: 10px; -fx-padding: 12 16 12 16; -fx-font-size: 13px; -fx-font-weight: bold; -fx-cursor: hand; ";
                if (isEmpty()) {
                    setStyle("-fx-background-color: transparent;");
                } else if (isSelected()) {
                    setStyle(base + "-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
                        + "-fx-border-color: white; -fx-border-width: 1.5px; -fx-border-radius: 10px;");
                } else if (isHover()) {
                    setStyle(base + "-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + TEXT + ";");
                } else {
                    setStyle(base + "-fx-background-color: transparent; -fx-text-fill: " + TEXT + ";");
                }
            }
        });

        // --- Right: detail cards of the selected category (scrollable) ---
        VBox plantsContainer = new VBox(16);
        plantsContainer.setPadding(new Insets(0, 8, 0, 0));
        plantsContainer.setFillWidth(true);

        ScrollPane scrollPane = new ScrollPane(plantsContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setMinWidth(0);
        scrollPane.setStyle("-fx-background: " + BG_DEEP + "; -fx-background-color: " + BG_DEEP + "; -fx-border-color: transparent;");
        HBox.setHgrow(scrollPane, Priority.ALWAYS);

        // Shows the details of the selected plant category or pest.
        categoryList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selectedCategory) -> {
            plantsContainer.getChildren().clear();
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
            categoryList.requestFocus();
        });
        pestsTab.setOnAction(e -> {
            List<String> pestNames = new ArrayList<>();
            for (PestData pest : pestData) pestNames.add(pest.name);
            categoryList.getItems().setAll(pestNames);
            categoryList.getSelectionModel().selectFirst();
            categoryList.requestFocus();
        });

        categoryList.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.UP
                && categoryList.getSelectionModel().getSelectedIndex() == 0) {
                (pestsTab.isSelected() ? pestsTab : plantsTab).requestFocus();
                event.consume();
            } else if (event.getCode() == javafx.scene.input.KeyCode.LEFT) {
                plantsTab.requestFocus();
                if (!plantsTab.isSelected()) plantsTab.fire();
                event.consume();
            } else if (event.getCode() == javafx.scene.input.KeyCode.RIGHT) {
                pestsTab.requestFocus();
                if (!pestsTab.isSelected()) pestsTab.fire();
                event.consume();
            }
        });

        categoryList.getSelectionModel().selectFirst();

        VBox categoryPanel = new VBox(10, sectionTabs, categoryList);
        categoryPanel.setPrefWidth(200);
        categoryPanel.setMinWidth(200);
        VBox.setVgrow(categoryList, Priority.ALWAYS);

        HBox content = new HBox(18, categoryPanel, scrollPane);
        setCenter(content);
    }

    public void focusPlantsTab() {
        plantsTab.requestFocus();
    }

    public void setOnReturnToMainNavigation(Runnable callback) {
        onReturnToMainNavigation = callback;
    }

    // Detail card of one plant
    private VBox createPlantDetailCard(PlantData p, String category) {
        VBox card = new VBox(14);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px;");

        // Icon at the top left (an emoji if there is no PNG icon)
        Node iconNode = getPlantIconNode(p.iconAsset, p.fallbackEmoji, 48);

        Label nameLabel = new Label(p.name);
        nameLabel.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 18px; -fx-font-weight: bold;");

        Label categoryBadge = new Label(category);
        categoryBadge.setStyle("-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + LIME + "; "
            + "-fx-background-radius: 8px; -fx-padding: 2 8 2 8; -fx-font-size: 11px; -fx-font-weight: bold;");

        HBox titleBox = new HBox(8, nameLabel, categoryBadge);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        VBox headerInfo = new VBox(2, titleBox);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Label yieldLabel = new Label("Yield: " + p.yield);
        yieldLabel.setStyle("-fx-text-fill: " + LIME + "; -fx-font-size: 13px; -fx-font-weight: bold;");

        Label matureLabel = new Label("Mature: Day " + p.mature);
        matureLabel.setStyle("-fx-text-fill: " + WATER + "; -fx-font-size: 13px; -fx-font-weight: bold;");

        VBox rightStats = new VBox(2, yieldLabel, matureLabel);
        rightStats.setAlignment(Pos.TOP_RIGHT);

        HBox topRow = new HBox(12, iconNode, headerInfo, sp, rightStats);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(p.description);
        description.setWrapText(true);
        description.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 13px;");

        // Soil need and harvests of the category (Table 3-2)
        Config.CategoryData categoryData = Config.category(Config.species(p.species).category());
        String harvests = categoryData.repeatHarvest()
            ? categoryData.harvestsPerPlant() + " harvests, regrows in " + categoryData.regrowthDays() + " days"
            : "1 harvest, then the plant is removed";
        double[] harmful = vrscb.model.PlantFactory.create(p.species, new vrscb.model.SoilModule(), new Random(0), null)
            .getHarmfulTemperatures();
        Label careInfo = new Label("Soil quality need: " + Percent.of(categoryData.soilQualityNeed()) + "   ·   " + harvests
            + String.format(Locale.ROOT, "   ·   loses health at %.0f °C or colder and %.0f °C or hotter", harmful[0], harmful[1]));
        careInfo.setWrapText(true);
        careInfo.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 12px;");

        // Growth stages
        HBox stagesRow = new HBox(8);
        stagesRow.getChildren().addAll(
            createStageTile("Seed", p.seed + " d"),
            createStageTile("Seedling", p.seedling + " d"),
            createStageTile("Vegetative", p.vegetative + " d"),
            createStageTile("Flowering", p.flowering.equals("—") ? "—" : p.flowering + " d")
        );

        card.getChildren().addAll(topRow, description, careInfo, stagesRow);
        return card;
    }

    private VBox createPestDetailCard(PestData pest) {
        VBox card = new VBox(10);
        card.setMaxWidth(Double.MAX_VALUE);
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

        // Uses the default emoji if there is no icon file
        Label emojiLabel = new Label(fallbackEmoji);
        emojiLabel.setStyle("-fx-font-size: 28px;");
        return emojiLabel;
    }

    private VBox createStageTile(String stageName, String days) {
        Label name = new Label(stageName);
        name.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 10px; -fx-font-weight: bold;");

        Label val = new Label(days);
        val.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 12px; -fx-font-weight: bold;");

        VBox tile = new VBox(3, name, val);
        tile.setPadding(new Insets(8, 12, 8, 12));
        tile.setStyle("-fx-background-color: " + BG + "; -fx-background-radius: 8px; -fx-border-color: " + BORDER + "; -fx-border-radius: 8px;");
        HBox.setHgrow(tile, Priority.ALWAYS);
        return tile;
    }
}