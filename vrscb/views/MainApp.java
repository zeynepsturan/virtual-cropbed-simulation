package vrscb.views;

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

    @Override
    public void start(Stage primaryStage) {
        GameState savedState = null;
        String loadWarning = null;
        try {
            savedState = SaveManager.load();
        } catch (IOException ex) {
            loadWarning = "Saved backyard could not be loaded; a new backyard will start. " + ex.getMessage();
            System.err.println(loadWarning);
        }

        Backyard backyard;
        if (savedState == null) {
            backyard = new Backyard("My Backyard");
        } else {
            try {
                backyard = Backyard.restore(savedState);
            } catch (IllegalArgumentException | GardenException ex) {
                loadWarning = "Saved backyard could not be restored; a new backyard will start. " + ex.getMessage();
                System.err.println(loadWarning);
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
        primaryStage.show();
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
