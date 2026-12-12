package vrscb.views;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        MainScreenView mainView = new MainScreenView();
        
        Scene scene = new Scene(mainView.getRoot(), 1000, 650);
        
        primaryStage.setTitle("Virtual Raised-Bed Crop Simulator");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}