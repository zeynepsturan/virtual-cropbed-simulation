package vrscb.views;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import vrscb.model.Backyard;
import vrscb.model.GameState;
import vrscb.model.GardenException;
import vrscb.model.SaveManager;

import java.io.File;
import java.io.IOException;

public class MainApp extends Application {

    private MainScreenView mainView;
    private boolean allowClose;

    /** Shown to the Gardener; the technical reason is only written to the console. */
    private static final String LOAD_WARNING = "The saved backyard could not be opened "
        + "(the save file is damaged or from another version). A new backyard will start.";

    @Override
    public void start(Stage primaryStage) {
        GameState savedState = null;
        String loadWarning = null;
        try {
            savedState = SaveManager.load();
        } catch (IOException ex) {
            loadWarning = LOAD_WARNING;
            System.err.println("Could not load the save file: " + ex.getMessage());
        }

        Backyard backyard;
        if (savedState == null) {
            backyard = new Backyard("My Backyard");
        } else {
            try {
                backyard = Backyard.restore(savedState);
            } catch (IllegalArgumentException | GardenException ex) {
                loadWarning = LOAD_WARNING;
                System.err.println("Could not restore the save file: " + ex.getMessage());
                backyard = new Backyard("My Backyard");
                savedState = null;
            }
        }

        mainView = new MainScreenView(backyard, savedState != null, loadWarning);

        Scene scene = new Scene(mainView.getRoot(), 1000, 650);

        primaryStage.setTitle("Virtual Raised-Bed Crop Simulator");
        File logoFile = AppAsset.resolve("assets/logo.png");
        if (logoFile.isFile()) {
            primaryStage.getIcons().add(new Image(logoFile.toURI().toString()));
        }
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(event -> {
            if (allowClose) return;
            if (mainView.isWelcomeScreenVisible()) {
                allowClose = true;
                return;
            }
            event.consume();
            mainView.showExitConfirmation(
                () -> {
                    if (mainView.pauseAndSaveForExit()) {
                        allowClose = true;
                        primaryStage.close();
                    }
                },
                () -> {
                    allowClose = true;
                    primaryStage.close();
                });
        });
        installWindowSizeHelp(primaryStage, scene);
        primaryStage.show();
    }

    /**
     * Some window systems (for example WSLg on Windows) ignore the maximize button of a JavaFX
     * window. When the window is maximized but still small, it is moved and sized to the screen
     * here. F11 switches full screen on and off.
     */
    private static void installWindowSizeHelp(Stage stage, Scene scene) {
        stage.maximizedProperty().addListener((obs, wasMaximized, maximized) -> {
            if (!maximized) return;
            Platform.runLater(() -> {
                Rectangle2D screen = Screen.getScreensForRectangle(stage.getX(), stage.getY(),
                    Math.max(1, stage.getWidth()), Math.max(1, stage.getHeight()))
                    .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
                if (stage.getWidth() < screen.getWidth() - 50 || stage.getHeight() < screen.getHeight() - 50) {
                    stage.setX(screen.getMinX());
                    stage.setY(screen.getMinY());
                    stage.setWidth(screen.getWidth());
                    stage.setHeight(screen.getHeight());
                }
            });
        });
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
                event.consume();
            }
        });
        stage.setFullScreenExitHint("Press F11 or Esc to leave full screen.");
    }

    @Override
    public void stop() {
        if (mainView != null) {
            mainView.stopSimulationLoop();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
