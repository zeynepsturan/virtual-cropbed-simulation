package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.Cursor;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import vrscb.model.Backyard;
import vrscb.model.Config;
import vrscb.model.ControlPanel;
import vrscb.model.GardenException;
import vrscb.model.GardenTool;
import vrscb.model.SaveManager;
import vrscb.model.Plant;
import vrscb.model.RaisedBed;
import vrscb.model.Species;
import vrscb.model.SimulationClock;
import vrscb.model.SimulationSpeed;
import vrscb.model.Weather;
import vrscb.model.WeatherType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class MainScreenView {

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
    private static final String AMBER_BG = AppStyles.AMBER_BG;
    private static final String AMBER = AppStyles.AMBER;

    private StackPane overlayRoot;
    private AddPlantDialog plantDialog;
    private WeatherSettingsDialog weatherDialog;
    private ConfirmationDialog confirmationDialog;
    private BorderPane mainLayout;
    private WelcomeScreenView welcomeScreen;
    private Region modalBackdrop;
    private ToggleButton topDownTab;
    private ToggleButton cardGardenTab;
    private ToggleButton wikiTab;
    
    // All pages
    private BorderPane cardGardenPage;
    private BorderPane topDownGardenPage;
    private PlantWikiView wikiView;
    private HarvestHistoryView harvestHistoryView;

    private TopDownGardenView topDownGardenView;
    private final ImageView toolCursorView = new ImageView();
    private final List<Label> actionFeedbackLabels = new ArrayList<>();
    private final PauseTransition actionFeedbackTimeout = new PauseTransition(Duration.seconds(3.5));
    /** Plants that died during the last update of the clock; the listener only remembers them (FR-15). */
    private final List<Plant> diedPlants = new ArrayList<>();
    private RaisedBed lastTargetBed;
    private int lastTargetSlotIdx = -1;
    private BedCapacityDialog bedDialog;
    private String activeToolName = "Navigate";
    
    private FlowPane bedsContainer;

    // ---------- MODEL ----------
    private final Backyard backyard;
    private final SimulationClock clock;
    private final boolean hasSavedGarden;
    private final String startupLoadWarning;
    private AnimationTimer simulationLoop;
    private String lastSaveError;

    // Both garden pages (Top-Down and Card View) build their own control bar,
    // so every live badge is kept in a list and refreshed together.
    private final List<Label> dayBadges = new ArrayList<>();
    private final List<Label> weatherBadges = new ArrayList<>();
    private final List<Button> pauseButtons = new ArrayList<>();
    private final List<Button> addDayButtons = new ArrayList<>();
    private final List<ToggleButton> speedButtons = new ArrayList<>();
    private final List<ToggleButton> toolButtons = new ArrayList<>();
    private final List<Label> statusLabels = new ArrayList<>();
    private final List<Label> harvestTotalLabels = new ArrayList<>();

    private static final Map<WeatherType, String> WEATHER_ICONS = new EnumMap<>(Map.of(
        WeatherType.SUNNY, "☀",
        WeatherType.CLOUDY, "☁",
        WeatherType.RAINY, "🌧"
    ));

    public MainScreenView(Backyard backyard) {
        this(backyard, false, null);
    }

    public MainScreenView(Backyard backyard, boolean hasSavedGarden, String startupLoadWarning) {
        this.backyard = Objects.requireNonNull(backyard, "backyard");
        this.clock = backyard.getClock();
        this.hasSavedGarden = hasSavedGarden;
        this.startupLoadWarning = startupLoadWarning;
        // The listener is called inside the clock update, so it only stores the plant.
        // The message is shown after the update (a dialog that blocks is not allowed there).
        backyard.setPlantListener(diedPlants::add);
        createUI();
        refreshSimulationInfo();
        if (startupLoadWarning != null) {
            updateError(startupLoadWarning);
            welcomeScreen.showNotice(startupLoadWarning);
        }
        startSimulationLoop();
    }

    public Parent getRoot() {
        return overlayRoot;
    }

    public boolean isWelcomeScreenVisible() {
        return welcomeScreen.isVisible();
    }

    // --- Simulation loop ---

    /**
     * Drives the passive SimulationClock from the JavaFX pulse (about 60 times a second).
     * Everything runs on the FX thread, so the model and the UI never race.
     * The UI refreshes after update() returns true, i.e. after the soil and all plants
     * have already processed the new day.
     */
    private void startSimulationLoop() {
        simulationLoop = new AnimationTimer() {
            private long lastFrame = -1;

            @Override
            public void handle(long now) {
                if (lastFrame < 0) {
                    lastFrame = now;
                    return;
                }
                double elapsedSeconds = (now - lastFrame) / 1_000_000_000.0;
                lastFrame = now;
                if (topDownGardenView != null) {
                    topDownGardenView.advanceRain(elapsedSeconds, clock.isRunning());
                }
                if (clock.update(elapsedSeconds)) {
                    refreshSimulationInfo();
                    refreshGarden();
                    announceDeaths();
                    saveSnapshot();
                }
            }
        };
        simulationLoop.start();
    }

    public void stopSimulationLoop() {
        if (simulationLoop != null) {
            simulationLoop.stop();
        }
    }

    /**
     * The gardener has left the welcome screen. FR-1: the new backyard starts at day 0 in the
     * PAUSED state, so the Gardener can add beds and plants before time starts. A saved backyard
     * continues on its own day, also PAUSED.
     */
    private void startSimulation() {
        welcomeScreen.setVisible(false);
        refreshSimulationInfo();
        updateStatus(hasSavedGarden
            ? "Welcome back. Day " + clock.getDay() + ", paused. Press Resume or +1 Day to continue."
            : "Day 0, paused. Add a bed and plants, then press Resume or +1 Day.");
    }

    // --- Control bar actions (UC-14, UC-18) ---

    /** FR-38: Pause while running, Resume while paused. */
    private void togglePause() {
        if (clock.isRunning()) {
            clock.pause();
            updateStatus("Simulation paused. Use +1 Day to advance one day at a time.");
        } else {
            clock.resume();
            updateStatus("Simulation running at " + clock.getSpeed().getLabel() + ".");
        }
        refreshSimulationInfo();
    }

    /** FR-39: only allowed while paused; the model rejects it otherwise. */
    private void advanceOneDay() {
        try {
            clock.advanceOneDay();
            refreshSimulationInfo();
            refreshGarden();
            updateStatus("Advanced to day " + clock.getDay() + ".");
            announceDeaths();
            saveSnapshot();
        } catch (GardenException ex) {
            updateError(ex.getMessage());
        }
    }

    /** FR-37: the day in progress keeps its length; the new speed applies from the next day. */
    private void changeSpeed(SimulationSpeed speed) {
        clock.setSpeed(speed);
        refreshSimulationInfo();
        // 8x is 0.5 s a day; the other speeds are whole seconds.
        double seconds = speed.getSecondsPerDay();
        String secondsText = seconds == Math.rint(seconds)
            ? String.valueOf((long) seconds)
            : String.format(Locale.ROOT, "%.1f", seconds);
        updateStatus("Speed set to " + speed.getLabel() + " (one day every "
            + secondsText + " s), starting from the next day.");
    }

    /** Copies the current day, state, weather and speed from the model to the controls. */
    private void refreshSimulationInfo() {
        String dayText = "●  Day " + clock.getDay() + "  " + clock.getState();
        boolean running = clock.isRunning();
        for (Label badge : dayBadges) {
            badge.setText(dayText);
            styleBadge(badge, running ? LIME : SURFACE_2, running ? BG : MUTED);
        }

        String weatherText = describeWeather(clock.getCurrentWeather());
        for (Label badge : weatherBadges) {
            badge.setText(weatherText);
        }
        if (topDownGardenView != null) {
            topDownGardenView.setRainy(clock.getCurrentWeather().getType() == WeatherType.RAINY);
        }

        String pauseText = running ? "⏸  Pause" : "▶  Resume";
        for (Button btn : pauseButtons) {
            btn.setText(pauseText);
        }
        // +1 Day only makes sense while paused (Figure 3-5).
        for (Button btn : addDayButtons) {
            btn.setDisable(running);
        }
        // Keeps the speed buttons of both pages in step with the model.
        for (ToggleButton btn : speedButtons) {
            btn.setSelected(btn.getUserData() == clock.getSpeed());
        }
    }

    private static String describeWeather(Weather weather) {
        String icon = WEATHER_ICONS.getOrDefault(weather.getType(), "");
        return String.format(Locale.ROOT, "%s  %s %.0f°C  %s",
            icon,
            weather.getType(),
            weather.getTemperature(),
            weather.getTemperatureState().name().replace('_', ' '));
    }

    private void createUI() {
        mainLayout = new BorderPane();
        mainLayout.setPrefSize(1000, 650);
        mainLayout.setStyle("-fx-background-color: " + BG + ";");

        // Pages
        cardGardenPage = createCardGardenPage();
        topDownGardenPage = createTopDownGardenPage();
        wikiView = new PlantWikiView();

        mainLayout.setTop(createHeader());
        mainLayout.setCenter(topDownGardenPage);

        int savedDay = clock.getDay();

        welcomeScreen = new WelcomeScreenView(
            hasSavedGarden,
            savedDay,
            this::startSimulation,
            () -> {
                if (!hasSavedGarden) {
                    // Nothing would be overwritten, so no confirmation is needed.
                    startSimulation();
                    return;
                }
                showNewBackyardConfirmation();
            }
        );

        // 1. Add plant dialog
        plantDialog = new AddPlantDialog(
            () -> hideAddPlantPopup(),
            (plantName) -> addPlantToTarget(plantName)
        );
        plantDialog.setVisible(false);

        // Bed capacity dialog (add bed, change capacity)
        bedDialog = new BedCapacityDialog(() -> bedDialog.setVisible(false));
        bedDialog.setVisible(false);

        // 2. Weather settings dialog
        weatherDialog = new WeatherSettingsDialog(
            () -> weatherDialog.setVisible(false),
            (sunny, cloudy, rainy, offsetText) -> {
                // FR-28 to FR-30: the model validates and normalizes; a GardenException keeps the dialog open.
                ControlPanel panel = backyard.getControlPanel();
                panel.setWeather(sunny, cloudy, rainy, ControlPanel.parseTemperatureOffset(offsetText));
                weatherDialog.setVisible(false);
                updateStatus(String.format(Locale.ROOT,
                    "Weather settings saved: sunny %d %%, cloudy %d %%, rainy %d %%. They are used from the next day.",
                    (int) panel.getPercentage(WeatherType.SUNNY), (int) panel.getPercentage(WeatherType.CLOUDY),
                    (int) panel.getPercentage(WeatherType.RAINY)));
            }
        );
        weatherDialog.setVisible(false);

        // 3. Confirmation dialog for risky actions
        confirmationDialog = new ConfirmationDialog(
            () -> confirmationDialog.setVisible(false)
        );
        confirmationDialog.setVisible(false);

        harvestHistoryView = new HarvestHistoryView(() -> {
            // "Back to garden" goes back to the top-down page
            mainLayout.setCenter(topDownGardenPage);
        });

        modalBackdrop = new Region();
        modalBackdrop.setStyle("-fx-background-color: rgba(0, 0, 0, 0.32);");
        modalBackdrop.setPickOnBounds(true);
        modalBackdrop.setVisible(false);
        modalBackdrop.setOnMouseClicked(event -> {
            dismissVisibleModal();
            event.consume();
        });

        // The welcome screen is below the dialogs, so the exit confirmation is visible on it too.
        overlayRoot = new StackPane(mainLayout, welcomeScreen, modalBackdrop, plantDialog, weatherDialog, bedDialog, confirmationDialog);
        Runnable syncModalBackdrop = () -> modalBackdrop.setVisible(
            plantDialog.isVisible() || weatherDialog.isVisible()
                || bedDialog.isVisible() || confirmationDialog.isVisible());
        plantDialog.visibleProperty().addListener((obs, oldValue, newValue) -> syncModalBackdrop.run());
        weatherDialog.visibleProperty().addListener((obs, oldValue, newValue) -> syncModalBackdrop.run());
        bedDialog.visibleProperty().addListener((obs, oldValue, newValue) -> syncModalBackdrop.run());
        confirmationDialog.visibleProperty().addListener((obs, oldValue, newValue) -> syncModalBackdrop.run());
        installOverlayKeyboard();
        actionFeedbackTimeout.setOnFinished(event -> {
            for (Label label : actionFeedbackLabels) {
                label.setVisible(false);
                label.setManaged(false);
                label.setText("");
            }
        });

        toolCursorView.setFitWidth(40);
        toolCursorView.setFitHeight(40);
        toolCursorView.setPreserveRatio(true);
        toolCursorView.setManaged(false);
        toolCursorView.setMouseTransparent(true);
        toolCursorView.setVisible(false);
        overlayRoot.getChildren().add(toolCursorView);
        overlayRoot.addEventFilter(MouseEvent.MOUSE_ENTERED, this::updateToolCursorPosition);
        overlayRoot.addEventFilter(MouseEvent.MOUSE_MOVED, this::updateToolCursorPosition);
        overlayRoot.addEventFilter(MouseEvent.MOUSE_DRAGGED, this::updateToolCursorPosition);
        overlayRoot.addEventFilter(MouseEvent.MOUSE_EXITED, e -> {
            if (e.getTarget() == overlayRoot) toolCursorView.setVisible(false);
        });
        StackPane.setAlignment(welcomeScreen, Pos.CENTER);
        StackPane.setAlignment(plantDialog, Pos.CENTER);
        StackPane.setAlignment(weatherDialog, Pos.CENTER);
        StackPane.setAlignment(confirmationDialog, Pos.CENTER);
    }

    // --- 1. HEADER: SEKMELER ---
    private HBox createHeader() {
        HBox header = new HBox(4);
        header.setPadding(new Insets(0, 20, 0, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: " + BG + "; -fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");

        ToggleGroup tabGroup = new ToggleGroup();
        
        topDownTab = createTab("🗺  Top-Down Grid", tabGroup);
        cardGardenTab = createTab("🌱  Card View", tabGroup);
        wikiTab = createTab("📖  Wiki", tabGroup);
        
        topDownTab.setSelected(true);

        topDownTab.setOnAction(e -> mainLayout.setCenter(topDownGardenPage));
        cardGardenTab.setOnAction(e -> mainLayout.setCenter(cardGardenPage));
        wikiTab.setOnAction(e -> {
            mainLayout.setCenter(wikiView);
            wikiView.focusPlantsTab();
        });
        wikiView.setOnReturnToMainNavigation(wikiTab::requestFocus);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label subtitle = new Label("Virtual Raised-Bed Crop Simulator");
        subtitle.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");

        header.getChildren().addAll(topDownTab, cardGardenTab, wikiTab, spacer, subtitle);
        header.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.DOWN && wikiTab.isFocused()) {
                wikiView.focusPlantsTab();
                event.consume();
            }
        });
        KeyboardNavigation.installLinear(header, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);
        return header;
    }

    // Top-down page
    private BorderPane createTopDownGardenPage() {
    BorderPane page = new BorderPane();
    page.setTop(createControls());
    page.setLeft(createSidebar());
    
    topDownGardenView = new TopDownGardenView(backyard);

    // Without a tool a click on an empty slot opens the AddPlantDialog; with a tool the tool is used.
    topDownGardenView.setOnEmptySlotClicked((bed, slotIdx) -> {
        if (backyard.getControlPanel().getSelectedTool() != null) {
            applySelectedTool(bed, null);
            return;
        }
        this.lastTargetBed = bed;
        this.lastTargetSlotIdx = slotIdx;
        showAddPlantPopup(bed.getName(), bed.getPlantCount(), bed.getCapacity());
    });
    topDownGardenView.setOnPlantSlotClicked((bed, slotIdx) -> {
        Plant plant = bed.getPlantAt(slotIdx);
        if (backyard.getControlPanel().getSelectedTool() != null) {
            applySelectedTool(bed, plant);
        } else {
            showRemovePlantConfirmation(bed, plant); // FR-10
        }
    });
    topDownGardenView.setOnResizeBedRequested(this::showChangeCapacityDialog);
    topDownGardenView.setOnRemoveBedRequested(bed ->
        showRemoveBedConfirmationDialog(bed.getName(), () -> removeBed(bed)));

    page.setCenter(topDownGardenView);
    page.setBottom(createStatusBar());
    return page;
}

    // Card view page
    private BorderPane createCardGardenPage() {
        BorderPane page = new BorderPane();
        page.setTop(createControls());
        page.setLeft(createSidebar());
        page.setCenter(createCenterGrid());
        page.setBottom(createStatusBar());
        return page;
    }

    // --- KONTROL BARI ---
    private VBox createControls() {
        HBox controls = new HBox(10);
        controls.setPadding(new Insets(12, 20, 8, 20));
        controls.setAlignment(Pos.CENTER_LEFT);

        // Texts are filled in by refreshSimulationInfo() from the model.
        Label dayBadge = createBadge("", LIME, BG);
        Label weatherBadge = createBadge("", AMBER_BG, AMBER);
        dayBadges.add(dayBadge);
        weatherBadges.add(weatherBadge);

        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        // One button per SimulationSpeed (FR-37); the speed travels in the button's userData.
        ToggleGroup speedGroup = new ToggleGroup();
        HBox speedBox = new HBox(4);
        for (SimulationSpeed speed : SimulationSpeed.values()) {
            ToggleButton speedBtn = createSpeedButton(speed.getLabel(), speedGroup);
            speedBtn.setUserData(speed);
            speedBtn.setOnAction(e -> changeSpeed(speed));
            speedButtons.add(speedBtn);
            speedBox.getChildren().add(speedBtn);
        }
        KeyboardNavigation.installLinear(speedBox, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);
        speedBox.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.UP) {
                focusCurrentPageTab();
                event.consume();
            }
        });

        Button pauseBtn = createPrimaryButton("");
        Button addDayBtn = createGhostButton("+1 Day");
        Button resetBtn = createGhostButton("⟲  Reset");
        pauseButtons.add(pauseBtn);
        addDayButtons.add(addDayBtn);

        pauseBtn.setOnAction(e -> togglePause());
        addDayBtn.setOnAction(e -> advanceOneDay());
        // The Reset button asks for confirmation first
        resetBtn.setOnAction(e -> showResetConfirmationDialog());

        controls.getChildren().addAll(dayBadge, weatherBadge, spacer2, speedBox, pauseBtn, addDayBtn, resetBtn);
        KeyboardNavigation.installLinear(controls, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);

        HBox nav = new HBox(8);
        nav.setPadding(new Insets(4, 20, 12, 20));
        nav.setAlignment(Pos.CENTER_LEFT);
        nav.setStyle("-fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");

        Button weatherSettingsBtn = createLinkButton("⚙  Weather settings");
        weatherSettingsBtn.setOnAction(e -> {
            ControlPanel panel = backyard.getControlPanel();
            weatherDialog.setValues((int) panel.getPercentage(WeatherType.SUNNY),
                (int) panel.getPercentage(WeatherType.CLOUDY), (int) panel.getPercentage(WeatherType.RAINY),
                panel.getTemperatureOffset());
            weatherDialog.setVisible(true);
        });

        Button harvestHistoryBtn = createLinkButton("🕘  Harvest history");
        harvestHistoryBtn.setOnAction(e -> {
            harvestHistoryView.setRecords(backyard.getHarvestHistory());
            mainLayout.setCenter(harvestHistoryView);
        });

        Label actionFeedback = new Label();
        actionFeedback.setMaxWidth(520);
        actionFeedback.setWrapText(true);
        actionFeedback.setPadding(new Insets(0, 8, 0, 8));
        actionFeedback.setVisible(false);
        actionFeedback.setManaged(false);
        actionFeedbackLabels.add(actionFeedback);

        Region spacer3 = new Region();
        HBox.setHgrow(spacer3, Priority.ALWAYS);

        nav.getChildren().addAll(weatherSettingsBtn, harvestHistoryBtn, actionFeedback, spacer3);
        KeyboardNavigation.installLinear(nav, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);

        return new VBox(controls, nav);
    }

    private void focusCurrentPageTab() {
        if (mainLayout.getCenter() == cardGardenPage) {
            cardGardenTab.requestFocus();
        } else if (mainLayout.getCenter() == wikiView) {
            wikiTab.requestFocus();
        } else {
            topDownTab.requestFocus();
        }
    }

    // --- Methods that open the dialogs ---
    
    // Opens the reset confirmation
    public void showResetConfirmationDialog() {
        confirmationDialog.showResetConfirmation(() -> {
            confirmationDialog.setVisible(false);
            // FR-41: day 0, PAUSED; plants, pests and harvest history removed; beds kept.
            backyard.reset();
            diedPlants.clear();
            refreshSimulationInfo();
            refreshGarden();
            updateStatus("Simulation reset to day 0. Press Resume to start again.");
            saveSnapshot();
        });
        confirmationDialog.setVisible(true);
    }

    // Opens the remove bed confirmation
    public void showRemoveBedConfirmationDialog(String bedName, Runnable onRemove) {
        confirmationDialog.showRemoveBedConfirmation(bedName, () -> {
            confirmationDialog.setVisible(false);
            onRemove.run();
        });
        confirmationDialog.setVisible(true);
    }

    // Opens the cannot harvest message
    public void showCannotHarvestDialog(String plantName, String bedName, int daysLeft) {
        confirmationDialog.showCannotHarvestWarning(plantName, bedName, daysLeft, () -> {
            confirmationDialog.setVisible(false);
        });
        confirmationDialog.setVisible(true);
    }

    public void showExitConfirmation(Runnable onSaveAndExit, Runnable onExitWithoutSaving) {
        confirmationDialog.showExitConfirmation(onSaveAndExit, onExitWithoutSaving);
        confirmationDialog.setVisible(true);
    }

    public boolean pauseAndSaveForExit() {
        clock.pause();
        refreshSimulationInfo();
        boolean saved = saveSnapshot();
        if (!saved) confirmationDialog.showSaveError(lastSaveError);
        return saved;
    }

    private boolean saveSnapshot() {
        try {
            SaveManager.save(backyard.snapshot());
            lastSaveError = null;
            return true;
        } catch (IOException ex) {
            lastSaveError = ex.getMessage() == null ? "An I/O error occurred." : ex.getMessage();
            String message = "Could not save the garden: " + lastSaveError;
            updateError(message);
            showActionFeedback(message, true);
            return false;
        }
    }

    /** The dialog or screen on top that gets the keyboard, or null when the main screen has it. */
    private Region topOverlay() {
        for (Region overlay : List.of(confirmationDialog, bedDialog, weatherDialog, plantDialog, welcomeScreen)) {
            if (overlay.isVisible()) {
                return overlay;
            }
        }
        return null;
    }

    /**
     * Keyboard rules while the welcome screen or a dialog is open:
     * the keys go to it and never to the hidden main screen, Enter presses the focused button
     * (or the default button of the dialog) and Escape closes the dialog like a click on the backdrop.
     * When it closes, the focus goes to the dialog below it or back to the page tab.
     */
    private void installOverlayKeyboard() {
        overlayRoot.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            Region overlay = topOverlay();
            if (overlay == null || overlayRoot.getScene() == null) {
                return;
            }
            Node focused = overlayRoot.getScene().getFocusOwner();
            boolean focusInside = KeyboardNavigation.contains(overlay, focused);
            javafx.scene.input.KeyCode code = event.getCode();

            if (code == javafx.scene.input.KeyCode.ESCAPE) {
                if (overlay != welcomeScreen) {
                    dismissVisibleModal();
                }
                event.consume();
            } else if (code == javafx.scene.input.KeyCode.ENTER) {
                if (focusInside && (focused instanceof ButtonBase || focused instanceof TextInputControl)) {
                    return; // the focused button or text field handles Enter itself
                }
                ButtonBase defaultButton = KeyboardNavigation.findDefaultButton(overlay);
                if (defaultButton != null) {
                    defaultButton.fire();
                }
                event.consume();
            } else if (!focusInside && code != javafx.scene.input.KeyCode.F11) {
                KeyboardNavigation.focusInside(overlay);
                event.consume();
            }
        });

        for (Region overlay : List.of(welcomeScreen, plantDialog, weatherDialog, bedDialog, confirmationDialog)) {
            overlay.visibleProperty().addListener((obs, wasVisible, isVisible) ->
                javafx.application.Platform.runLater(this::moveFocusToTop));
        }
        // At start the welcome screen is on top.
        javafx.application.Platform.runLater(this::moveFocusToTop);
    }

    private void moveFocusToTop() {
        if (overlayRoot.getScene() == null) {
            return;
        }
        Node focused = overlayRoot.getScene().getFocusOwner();
        Region overlay = topOverlay();
        if (overlay != null) {
            if (!KeyboardNavigation.contains(overlay, focused)) {
                KeyboardNavigation.focusInside(overlay);
            }
        } else if (focused == null || !focused.isVisible() || !KeyboardNavigation.contains(mainLayout, focused)) {
            focusCurrentPageTab();
        }
    }

    private void dismissVisibleModal() {
        if (confirmationDialog.isVisible()) {
            confirmationDialog.setVisible(false);
        } else if (bedDialog.isVisible()) {
            bedDialog.setVisible(false);
        } else if (weatherDialog.isVisible()) {
            weatherDialog.setVisible(false);
        } else if (plantDialog.isVisible()) {
            hideAddPlantPopup();
        }
    }

    /** FR-3, FR-4: asks for the capacity of a new bed. */
    private void showAddBedDialog() {
        bedDialog.open("Add Bed", "A new raised bed with its own soil is added to the backyard (up to "
            + Config.MAX_BEDS + " beds).", "Add Bed", "3", text -> {
            // The model checks the capacity and the number of beds and throws a GardenException.
            RaisedBed bed = backyard.addBed(RaisedBed.parseCapacity(text));
            bedDialog.setVisible(false);
            refreshGarden();
            updateStatus(bed.getName() + " added with room for " + bed.getCapacity() + " plants.");
        });
    }

    /** FR-5: changes the capacity of a bed. */
    private void showChangeCapacityDialog(RaisedBed bed) {
        bedDialog.open("Change capacity of " + bed.getName(),
            bed.getName() + " has " + bed.getPlantCount() + " of " + bed.getCapacity() + " places in use.",
            "Change", String.valueOf(bed.getCapacity()), text -> {
                bed.setCapacity(RaisedBed.parseCapacity(text));
                bedDialog.setVisible(false);
                refreshGarden();
                updateStatus(bed.getName() + " now has room for " + bed.getCapacity() + " plants.");
            });
    }

    /** FR-6: the bed was confirmed for removal; its soil, plants and pests are removed with it. */
    private void removeBed(RaisedBed bed) {
        String name = bed.getName();
        backyard.removeBed(bed);
        refreshGarden();
        updateStatus(name + " removed.");
    }

    /** FR-2: a new backyard has no beds and starts again at day 0. */
    private void showNewBackyardConfirmation() {
        confirmationDialog.showCreateNewBackyardConfirmation(() -> {
            confirmationDialog.setVisible(false);
            backyard.createNewBackyard();
            refreshSimulationInfo();
            refreshGarden();
            welcomeScreen.setVisible(false);
            updateStatus("New backyard created. Add a bed to start.");
            saveSnapshot();
        });
        confirmationDialog.setVisible(true);
    }

    /**
     * FR-43, FR-44: uses the selected tool on the clicked bed or plant. The model changes the garden and
     * returns a message; if it refuses (for example a bed that still has plants for the Soil Tiller) the
     * garden is not changed and the reason is shown in the error colour (FR-53).
     */
    private void applySelectedTool(RaisedBed bed, Plant plant) {
        try {
            String message = backyard.getControlPanel().applySelectedTool(bed, plant);
            updateStatus(message);
            showActionFeedback(message, false);
        } catch (GardenException ex) {
            updateError(ex.getMessage());
            showActionFeedback(ex.getMessage(), true);
        }
        refreshGarden();
    }

    private void showActionFeedback(String message, boolean error) {
        String textColor = error ? AppStyles.ERROR_TEXT : TEXT;
        for (Label label : actionFeedbackLabels) {
            label.setText((error ? "✕  " : "✓  ") + message);
            label.setStyle("-fx-text-fill: " + textColor + "; -fx-font-size: 12px; -fx-font-weight: bold;");
            label.setManaged(true);
            label.setVisible(true);
        }
        actionFeedbackTimeout.playFromStart();
    }

    /** FR-10: asks before a plant, also a DEAD one, is removed; its harvest records stay in the history. */
    private void showRemovePlantConfirmation(RaisedBed bed, Plant plant) {
        confirmationDialog.showRemovePlantConfirmation(plant.getName(), bed.getName(), plant.isDead(), () -> {
            confirmationDialog.setVisible(false);
            bed.removePlant(plant);
            refreshGarden();
            updateStatus(plant.getName() + " removed from " + bed.getName() + ". Its place is free again.");
        });
        confirmationDialog.setVisible(true);
    }

    /** FR-8, FR-9: plants the chosen species in the slot that was clicked. */
    private void addPlantToTarget(String plantName) {
        if (lastTargetBed == null) {
            hideAddPlantPopup();
            return;
        }
        try {
            Species species = Species.valueOf(plantName.toUpperCase(Locale.ROOT));
            // A click on a card has no slot, so the first free place is used.
            Plant plant = lastTargetSlotIdx < 0
                ? lastTargetBed.addPlant(species)
                : lastTargetBed.addPlant(species, lastTargetSlotIdx);
            updateStatus(plant.getName() + " planted in " + lastTargetBed.getName() + ".");
        } catch (GardenException ex) {
            updateError(ex.getMessage());
        }
        hideAddPlantPopup();
        refreshGarden();
    }

    public void showAddPlantPopup(String bedName, int current, int capacity) {
        plantDialog.setBedInfo(bedName, current, capacity);
        plantDialog.setVisible(true);
        plantDialog.focusSelectedPlant();
    }

    public void hideAddPlantPopup() {
        plantDialog.setVisible(false);
    }

    private void selectTool(String toolName, String imagePath, String statusMessage) {
        activeToolName = toolName;
        showActiveTool();
        ControlPanel panel = backyard.getControlPanel();
        for (GardenTool tool : panel.getTools()) {
            if (tool.getName().equals(toolName)) {
                panel.selectTool(tool); // FR-43
            }
        }
        setToolCursor(imagePath);
        updateStatus(toolName + " selected - " + statusMessage);
    }

    /** Both garden pages have their own tool buttons, so the active tool is marked on both. */
    private void showActiveTool() {
        for (ToggleButton button : toolButtons) {
            button.setSelected(button.getText().equals(activeToolName));
        }
    }

    private void setToolCursor(String imagePath) {
        File imageFile = AppAsset.resolve(imagePath);
        if (!imageFile.isFile()) {
            throw new IllegalStateException("Tool cursor image not found: " + imagePath);
        }

        Image image = new Image(imageFile.toURI().toString());
        if (image.isError()) {
            throw new IllegalStateException("Unable to load tool cursor image: " + imagePath, image.getException());
        }

        toolCursorView.setImage(image);
        toolCursorView.setVisible(false);
    }

    private void updateToolCursorPosition(MouseEvent event) {
        Point2D position = overlayRoot.sceneToLocal(event.getSceneX(), event.getSceneY());
        toolCursorView.setLayoutX(position.getX() - toolCursorView.getFitWidth() / 2.0);
        toolCursorView.setLayoutY(position.getY() - toolCursorView.getFitHeight() / 2.0);

        boolean insideGarden = !"Navigate".equals(activeToolName)
            && topDownGardenView != null
            && topDownGardenView.isVisible()
            && topDownGardenView.getScene() != null
            && topDownGardenView.contains(topDownGardenView.sceneToLocal(event.getSceneX(), event.getSceneY()));

        if (insideGarden) {
            toolCursorView.setVisible(true);
            if (topDownGardenView != null) topDownGardenView.setCursor(Cursor.NONE);
            if (topDownGardenPage != null) topDownGardenPage.setCursor(Cursor.NONE);
            if (mainLayout != null) mainLayout.setCursor(Cursor.NONE);
            if (overlayRoot != null) overlayRoot.setCursor(Cursor.NONE);
            if (mainLayout != null && mainLayout.getScene() != null) {
                mainLayout.getScene().setCursor(Cursor.NONE);
            }
        } else {
            toolCursorView.setVisible(false);
            if (topDownGardenView != null) topDownGardenView.setCursor(Cursor.DEFAULT);
            if (topDownGardenPage != null) topDownGardenPage.setCursor(Cursor.DEFAULT);
            if (mainLayout != null) mainLayout.setCursor(Cursor.DEFAULT);
            if (overlayRoot != null) overlayRoot.setCursor(Cursor.DEFAULT);
            if (mainLayout != null && mainLayout.getScene() != null) {
                mainLayout.getScene().setCursor(Cursor.DEFAULT);
            }
        }
    }

    private void clearToolCursor() {
        activeToolName = "Navigate";
        showActiveTool();
        backyard.getControlPanel().selectTool(null);
        toolCursorView.setVisible(false);
        if (topDownGardenView != null) topDownGardenView.setCursor(Cursor.DEFAULT);
        if (topDownGardenPage != null) topDownGardenPage.setCursor(Cursor.DEFAULT);
        if (mainLayout != null) mainLayout.setCursor(Cursor.DEFAULT);
        if (overlayRoot != null) overlayRoot.setCursor(Cursor.DEFAULT);
        if (mainLayout != null && mainLayout.getScene() != null) {
            mainLayout.getScene().setCursor(Cursor.DEFAULT);
        }
        updateStatus("Navigate selected - browse the garden.");
    }

    // --- Sidebar ---
    private VBox createSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.setPrefWidth(200);
        sidebar.setPadding(new Insets(18, 16, 16, 16));
        sidebar.setStyle("-fx-background-color: " + BG + "; -fx-border-color: " + BORDER + "; -fx-border-width: 0 1 0 0;");

        Label toolsTitle = createSectionTitle("TOOLS");

        ToggleGroup toolGroup = new ToggleGroup();
        ToggleButton navigate = createToolButtonWithImage("assets/navigate_icon.png", "Navigate", toolGroup);
        ToggleButton wateringCan = createToolButtonWithImage("assets/watering_can_icon.png", "Watering Can", toolGroup);
        ToggleButton fertilizer  = createToolButtonWithImage("assets/fertilizer_tool_icon.png", "Fertilizer", toolGroup);
        ToggleButton soilTiller  = createToolButtonWithImage("assets/soil_tiller_icon.png", "Soil Tiller", toolGroup);
        ToggleButton pestControl = createToolButtonWithImage("assets/pest_control_tool_icon.png", "Pest Control", toolGroup);
        ToggleButton harvesting  = createToolButtonWithImage("assets/harvesting_tool_icon.png", "Harvesting", toolGroup);
        navigate.setSelected(true);
        toolButtons.addAll(List.of(navigate, wateringCan, fertilizer, soilTiller, pestControl, harvesting));
        navigate.setAlignment(Pos.CENTER_LEFT);
        navigate.setPadding(new Insets(0, 0, 0, 14));
        if (navigate.getGraphic() != null) {
            navigate.getGraphic().setTranslateX(-5);
        }

        navigate.setOnAction(e -> clearToolCursor());
        wateringCan.setOnAction(e -> selectTool("Watering Can", "assets/watering_can_cursor.png", "click a bed to water it."));
        fertilizer.setOnAction(e -> selectTool("Fertilizer", "assets/fertilizer_tool_cursor.png", "click a bed to fertilize it."));
        soilTiller.setOnAction(e -> selectTool("Soil Tiller", "assets/soil_tiller_cursor.png", "click a bed to till the soil."));
        pestControl.setOnAction(e -> selectTool("Pest Control", "assets/pest_control_tool_cursor.png", "click a bed to treat pests."));
        harvesting.setOnAction(e -> selectTool("Harvesting", "assets/harvesting_tool_cursor.png", "click a bed to harvest."));

        Region sep = new Region();
        sep.setMinHeight(1);
        sep.setMaxHeight(1);
        sep.setStyle("-fx-background-color: " + BORDER + ";");
        VBox.setMargin(sep, new Insets(10, 0, 6, 0));

        Label backyardTitle = createSectionTitle("BACKYARD");
        Button addBedBtn = createSidebarAction("+  Add Bed");
        Button newBackyardBtn = createSidebarAction("New Backyard");

        addBedBtn.setOnAction(e -> showAddBedDialog());
        newBackyardBtn.setOnAction(e -> showNewBackyardConfirmation());

        sidebar.getChildren().addAll(
            toolsTitle, navigate, wateringCan, fertilizer, soilTiller, pestControl, harvesting,
            sep,
            backyardTitle, addBedBtn, newBackyardBtn
        );
        KeyboardNavigation.installLinear(sidebar, javafx.scene.input.KeyCode.UP, javafx.scene.input.KeyCode.DOWN);
        return sidebar;
    }

    // --- Card view ---
    private ScrollPane createCenterGrid() {
        bedsContainer = new FlowPane(16, 16);
        bedsContainer.setPadding(new Insets(20));
        bedsContainer.setStyle("-fx-background-color: " + BG_DEEP + ";");

        refreshCards();

        ScrollPane scrollPane = new ScrollPane(bedsContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: " + BG_DEEP + "; -fx-background-color: " + BG_DEEP + "; -fx-border-color: transparent;");
        return scrollPane;
    }

    /** Draws one card for every bed of the model and the "Add Bed" card (FR-51). */
    private void refreshCards() {
        bedsContainer.getChildren().clear();
        for (RaisedBed bed : backyard.getBeds()) {
            bedsContainer.getChildren().add(createBedCard(bed));
        }
        bedsContainer.getChildren().add(createAddBedCard());
    }

    /**
     * The card of a bed: its plants (one dot per place), the soil moisture and the soil quality of the model.
     * Values are shown as percentages and a value in the warning colour needs attention (NFR-3).
     */
    private VBox createBedCard(RaisedBed bed) {
        VBox card = new VBox(8);
        card.setPrefSize(235, 190);
        card.setPadding(new Insets(14));

        String normal = "-fx-background-color: " + SURFACE + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + SURFACE_2 + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + LIME + "; -fx-border-radius: 14px; -fx-cursor: hand;";
        card.setStyle(normal);
        card.setOnMouseEntered(e -> card.setStyle(hover));
        card.setOnMouseExited(e -> card.setStyle(normal));

        Label nameLabel = new Label(bed.getName());
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        nameLabel.setTextFill(Color.web(TEXT));

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        HBox dots = new HBox(4);
        dots.setAlignment(Pos.CENTER_RIGHT);
        for (int i = 0; i < bed.getCapacity(); i++) {
            Plant plant = bed.getPlantAt(i);
            String fill = plant == null ? "transparent" : plant.isDead() ? AppStyles.ERROR_BORDER : LIME;
            Region dot = new Region();
            dot.setMinSize(9, 9);
            dot.setMaxSize(9, 9);
            dot.setStyle(plant != null
                ? "-fx-background-color: " + fill + "; -fx-background-radius: 5px;"
                : "-fx-background-color: transparent; -fx-border-color: " + BORDER + "; -fx-border-radius: 5px; -fx-background-radius: 5px;");
            dots.getChildren().add(dot);
        }
        HBox topRow = new HBox(6, nameLabel, sp, dots);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label countLabel = new Label(bed.getPlantCount() + "/" + bed.getCapacity() + " plants");
        countLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 11px;");

        double moisture = bed.getSoil().getMoisture();
        double quality = bed.getSoil().getQuality();
        boolean moistureWarning = moisture < Config.HYDRATION_DRY_LIMIT || moisture > Config.HYDRATION_WATERLOGGED_LIMIT;
        boolean qualityWarning = false; // a plant in the bed needs better soil (FR-22)
        for (Plant plant : bed.getPlants()) {
            qualityWarning |= !plant.isDead() && plant.isSoilInsufficient();
        }

        Label mLabel = createStatLabel("💧 Moisture", (int) Math.round(moisture * 100), moistureWarning);
        ProgressBar mBar = createBar(moisture, moistureWarning ? AppStyles.AMBER : WATER);
        Label qLabel = createStatLabel("✦ Quality", (int) Math.round(quality * 100), qualityWarning);
        ProgressBar qBar = createBar(quality, qualityWarning ? AppStyles.AMBER : LIME);

        Button resize = createCardButton("Capacity");
        resize.setOnAction(e -> showChangeCapacityDialog(bed));
        Button remove = createCardButton("Remove");
        remove.setOnAction(e -> showRemoveBedConfirmationDialog(bed.getName(), () -> removeBed(bed)));
        HBox buttons = new HBox(8, resize, remove);
        KeyboardNavigation.installLinear(buttons, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);

        card.getChildren().addAll(topRow, countLabel, mLabel, mBar, qLabel, qBar, buttons);

        // With a tool the click uses the tool on the bed; without a tool it adds a plant.
        card.setOnMouseClicked(event -> {
            if (backyard.getControlPanel().getSelectedTool() != null) {
                applySelectedTool(bed, null);
                return;
            }
            lastTargetBed = bed;
            lastTargetSlotIdx = -1;
            showAddPlantPopup(bed.getName(), bed.getPlantCount(), bed.getCapacity());
        });
        return card;
    }

    private Button createCardButton(String text) {
        Button button = new Button(text);
        String normal = "-fx-background-color: transparent; -fx-text-fill: " + MUTED + "; -fx-font-size: 11px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 6px; -fx-background-radius: 6px; -fx-cursor: hand;";
        String hover = "-fx-background-color: transparent; -fx-text-fill: " + LIME + "; -fx-font-size: 11px; "
            + "-fx-border-color: " + LIME + "; -fx-border-radius: 6px; -fx-background-radius: 6px; -fx-cursor: hand;";
        button.setStyle(normal);
        button.setOnMouseEntered(e -> button.setStyle(hover));
        button.setOnMouseExited(e -> button.setStyle(normal));
        return button;
    }

    private VBox createAddBedCard() {
        VBox card = new VBox();
        card.setPrefSize(235, 190);
        card.setAlignment(Pos.CENTER);

        String normal = "-fx-background-color: transparent; -fx-border-color: " + BORDER + "; "
            + "-fx-border-style: dashed; -fx-border-width: 2px; -fx-border-radius: 14px; "
            + "-fx-background-radius: 14px; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + AppStyles.LIME_WASH + "; -fx-border-color: " + LIME + "; "
            + "-fx-border-style: dashed; -fx-border-width: 2px; -fx-border-radius: 14px; "
            + "-fx-background-radius: 14px; -fx-cursor: hand;";
        card.setStyle(normal);

        Label addLabel = new Label("+  Add Bed");
        addLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-weight: bold; -fx-font-size: 13px;");
        card.getChildren().add(addLabel);

        card.setOnMouseEntered(e -> { card.setStyle(hover); addLabel.setStyle("-fx-text-fill: " + LIME + "; -fx-font-weight: bold; -fx-font-size: 13px;"); });
        card.setOnMouseExited(e -> { card.setStyle(normal); addLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-weight: bold; -fx-font-size: 13px;"); });
        card.setOnMouseClicked(event -> showAddBedDialog());
        return card;
    }

    // --- STATUS BAR ---
    private HBox createStatusBar() {
        HBox bar = new HBox();
        bar.setPadding(new Insets(9, 20, 9, 20));
        bar.setStyle("-fx-background-color: " + BG + "; -fx-border-color: " + BORDER + "; -fx-border-width: 1 0 0 0;");

        Label statusLabel = new Label("Navigate selected - browse the garden.");
        statusLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");
        statusLabels.add(statusLabel);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Label harvest = new Label();
        harvest.setStyle("-fx-text-fill: " + LIME + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        harvestTotalLabels.add(harvest);
        showHarvestTotal();

        bar.getChildren().addAll(statusLabel, sp, harvest);
        return bar;
    }

    // --- YARDIMCILAR ---
    private Label createBadge(String text, String bgColor, String textColor) {
        Label badge = new Label(text);
        badge.setPadding(new Insets(6, 12, 6, 12));
        styleBadge(badge, bgColor, textColor);
        return badge;
    }

    private void styleBadge(Label badge, String bgColor, String textColor) {
        badge.setStyle("-fx-background-color: " + bgColor + "; -fx-text-fill: " + textColor
            + "; -fx-background-radius: 16px; -fx-font-weight: bold; -fx-font-size: 11px;");
    }

    private Label createSectionTitle(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 11px; -fx-text-fill: " + MUTED + "; -fx-font-weight: bold; -fx-padding: 0 0 2 2;");
        return l;
    }

    private Label createStatLabel(String name, int percent, boolean warning) {
        Label l = new Label(name + "  " + percent + "%" + (warning ? "  ⚠" : ""));
        l.setStyle("-fx-text-fill: " + (warning ? AppStyles.AMBER : MUTED) + "; -fx-font-size: 11px;"
            + (warning ? " -fx-font-weight: bold;" : ""));
        return l;
    }

    private ProgressBar createBar(double value, String color) {
        ProgressBar bar = new ProgressBar(value);
        bar.setPrefWidth(207);
        bar.setPrefHeight(8);
        bar.setStyle("-fx-accent: " + color + "; -fx-control-inner-background: " + BORDER
            + "; -fx-text-box-border: transparent; -fx-background-radius: 4px;");
        return bar;
    }

    private ToggleButton createToolButtonWithImage(String imagePath, String text, ToggleGroup group) {
        File imageFile = AppAsset.resolve(imagePath);
        if (!imageFile.isFile()) {
            throw new IllegalStateException("Tool icon not found: " + imagePath);
        }

        Image image = new Image(imageFile.toURI().toString());
        if (image.isError()) {
            throw new IllegalStateException("Unable to load tool icon: " + imagePath, image.getException());
        }

        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(32);
        imageView.setFitHeight(32);
        imageView.setPreserveRatio(true);
        return createToolButton(imageView, text, group);
    }

    private ToggleButton createToolButton(Node icon, String text, ToggleGroup group) {
        ToggleButton btn = new ToggleButton(text);
        btn.setGraphic(icon);
        btn.setGraphicTextGap(8);
        btn.setToggleGroup(group);
        btn.setPrefWidth(168);
        btn.setPrefHeight(40);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(0, 0, 0, 14));

        String normal = "-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT
            + "; -fx-background-radius: 10px; -fx-font-weight: bold; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + TEXT
            + "; -fx-background-radius: 10px; -fx-font-weight: bold; -fx-cursor: hand;";
        String selected = "-fx-background-color: " + LIME + "; -fx-text-fill: " + BG
            + "; -fx-background-radius: 10px; -fx-font-weight: bold; -fx-cursor: hand;";

        btn.setStyle(normal);
        btn.setOnMouseEntered(e -> { if (!btn.isSelected()) btn.setStyle(hover); });
        btn.setOnMouseExited(e -> btn.setStyle(btn.isSelected() ? selected : normal));
        btn.selectedProperty().addListener((obs, was, is) -> btn.setStyle(is ? selected : normal));
        btn.setStyle(btn.isSelected() ? selected : normal);

        btn.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
            if (btn.isSelected()) e.consume();
        });
        return btn;
    }

    private ToggleButton createTab(String text, ToggleGroup group) {
        ToggleButton tab = new ToggleButton(text);
        tab.setToggleGroup(group);

        String base = "-fx-background-color: transparent; -fx-background-radius: 0; -fx-font-size: 15px; "
            + "-fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 16 18 13 18; "
            + "-fx-border-width: 0 0 3 0; -fx-focus-color: transparent; -fx-faint-focus-color: transparent; ";
        String normal = base + "-fx-text-fill: " + MUTED + "; -fx-border-color: transparent;";
        String hover = base + "-fx-text-fill: " + TEXT + "; -fx-border-color: transparent;";
        String selected = base + "-fx-text-fill: " + LIME + "; -fx-border-color: transparent transparent " + LIME + " transparent;";

        tab.setStyle(normal);
        tab.setOnMouseEntered(e -> { if (!tab.isSelected()) tab.setStyle(hover); });
        tab.setOnMouseExited(e -> tab.setStyle(tab.isSelected() ? selected : normal));
        tab.selectedProperty().addListener((obs, was, is) -> tab.setStyle(is ? selected : normal));
        tab.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
            if (tab.isSelected()) e.consume();
        });
        return tab;
    }

    private ToggleButton createSpeedButton(String text, ToggleGroup group) {
        ToggleButton btn = new ToggleButton(text);
        btn.setToggleGroup(group);
        btn.setPrefSize(40, 32);

        String normal = "-fx-background-color: " + SURFACE + "; -fx-text-fill: " + MUTED
            + "; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;";
        String selected = "-fx-background-color: " + TEXT + "; -fx-text-fill: " + BG
            + "; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;";

        btn.setStyle(normal);
        btn.selectedProperty().addListener((obs, was, is) -> btn.setStyle(is ? selected : normal));
        btn.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
            if (btn.isSelected()) e.consume();
        });
        return btn;
    }

    private Button createPrimaryButton(String text) {
        Button btn = new Button(text);
        btn.setPadding(new Insets(7, 14, 7, 14));
        String normal = "-fx-background-color: " + LIME + "; -fx-text-fill: " + BG
            + "; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + AppStyles.LIME_HOVER + "; -fx-text-fill: " + BG
            + "; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;";
        btn.setStyle(normal);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(normal));
        return btn;
    }

    private Button createGhostButton(String text) {
        Button btn = new Button(text);
        btn.setPadding(new Insets(7, 14, 7, 14));
        String normal = "-fx-background-color: transparent; -fx-text-fill: " + TEXT
            + "; -fx-border-color: " + BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + SURFACE_2 + "; -fx-text-fill: " + LIME
            + "; -fx-border-color: " + LIME + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;";
        btn.setStyle(normal);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(normal));
        return btn;
    }

    private Button createLinkButton(String text) {
        Button btn = new Button(text);
        btn.setPadding(new Insets(7, 12, 7, 12));
        String normal = "-fx-background-color: transparent; -fx-text-fill: " + MUTED
            + "; -fx-background-radius: 8px; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT
            + "; -fx-background-radius: 8px; -fx-cursor: hand;";
        btn.setStyle(normal);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(normal));
        return btn;
    }

    private Button createSidebarAction(String text) {
        Button btn = new Button(text);
        btn.setPrefWidth(168);
        btn.setPrefHeight(36);
        String normal = "-fx-background-color: transparent; -fx-text-fill: " + TEXT
            + "; -fx-border-color: " + BORDER + "; -fx-border-radius: 10px; -fx-background-radius: 10px; -fx-cursor: hand;";
        String hover = "-fx-background-color: " + SURFACE + "; -fx-text-fill: " + LIME
            + "; -fx-border-color: " + LIME + "; -fx-border-radius: 10px; -fx-background-radius: 10px; -fx-cursor: hand;";
        btn.setStyle(normal);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(normal));
        return btn;
    }

    private void updateStatus(String message) {
        for (Label statusLabel : statusLabels) {
            statusLabel.setText(message);
            statusLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");
        }
    }

    /** Shows a rejected action in the status bar in the error colour (FR-53). */
    private void updateError(String message) {
        for (Label statusLabel : statusLabels) {
            statusLabel.setText(message);
            statusLabel.setStyle("-fx-text-fill: " + AppStyles.ERROR_TEXT + "; -fx-font-size: 12px;");
        }
    }

    /** The total harvest of the backyard (FR-49), taken from its harvest history. */
    private void showHarvestTotal() {
        String text = String.format(Locale.ROOT, "Total harvest: %.2f kg", backyard.getTotalYieldKg());
        for (Label label : harvestTotalLabels) {
            label.setText(text);
        }
    }

    /** FR-15: tells the Gardener which plants died in the last day, in the error colour of the status bar. */
    private void announceDeaths() {
        if (diedPlants.isEmpty()) {
            return;
        }
        StringBuilder message = new StringBuilder();
        for (Plant plant : diedPlants) {
            RaisedBed bed = backyard.findBedOf(plant);
            if (message.length() > 0) {
                message.append(", ");
            }
            message.append(plant.getName()).append(bed == null ? "" : " in " + bed.getName());
        }
        String text = diedPlants.size() == 1
            ? message + " has died. Click the plant to remove it from the bed."
            : diedPlants.size() + " plants have died: " + message + ". Click a dead plant to remove it from its bed.";
        diedPlants.clear();
        updateError(text);
    }

    /** Draws the garden and the harvest total from the model again. */
    private void refreshGarden() {
        topDownGardenView.refresh();
        refreshCards();
        showHarvestTotal();
        harvestHistoryView.setRecords(backyard.getHarvestHistory());
    }
}