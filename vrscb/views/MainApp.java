package vrscb.views;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vrscb.model.Backyard;

public class MainApp extends Application {

    private MainScreenView mainView;

    @Override
    public void start(Stage primaryStage) {
        // The model: one backyard with its clock, weather manager and control panel.
        Backyard backyard = new Backyard("My Backyard");

        mainView = new MainScreenView(backyard);

        Scene scene = new Scene(mainView.getRoot(), 1000, 650);

        primaryStage.setTitle("Virtual Raised-Bed Crop Simulator");
        primaryStage.setScene(scene);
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
