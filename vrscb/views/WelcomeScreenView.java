package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.File;

public class WelcomeScreenView extends VBox {

    // ---------- PALET ----------
    private static final String BG        = "#1c1a1b";
    private static final String SURFACE   = "#262324";
    private static final String BORDER    = "#3a3638";
    private static final String TEXT      = "#ffffff";
    private static final String MUTED     = "#9a9496";
    private static final String LIME      = "#ccf231";

    private final Button continueBtn;
    private final Button createNewBtn;
    private final Label noticeLabel = new Label();

    public WelcomeScreenView(boolean hasSavedGarden, int savedDay, Runnable onContinue, Runnable onCreateNew) {
        setPrefSize(1000, 650);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setMinSize(0, 0);
        setAlignment(Pos.CENTER);
        setSpacing(20);
        setPadding(new Insets(30));

        setStyle("-fx-background-color: " + BG + ";");

        // --- Logo ---
        ImageView logoView = new ImageView();
        File logoFile = AppAsset.resolve("assets/tomato_4_fruiting.png");
        if (logoFile.exists()) {
            logoView.setImage(new Image(logoFile.toURI().toString()));
            logoView.setFitWidth(64);
            logoView.setFitHeight(64);
            logoView.setPreserveRatio(true);
        }

        // --- Title and subtitle ---
        Label titleLabel = new Label("Virtual Raised-Bed Crop Simulator");
        titleLabel.setTextFill(Color.web(TEXT));
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 20));

        Label subtitleLabel = new Label("Manage your soil, plan crops, and optimize yield.");
        subtitleLabel.setTextFill(Color.web(MUTED));
        subtitleLabel.setFont(Font.font("System", 12));

        VBox titleBox = new VBox(6, logoView, titleLabel, subtitleLabel);
        titleBox.setAlignment(Pos.CENTER);

        // --- Buttons ---
        VBox buttonBox = new VBox(12);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setMaxWidth(320);

        // Continue Button (Varsa Aktif)
        continueBtn = new Button(hasSavedGarden ? "Continue Backyard (Day " + savedDay + ")" : "No Saved Backyard");
        continueBtn.setPrefSize(320, 42);
        continueBtn.setDisable(!hasSavedGarden);

        if (hasSavedGarden) {
            continueBtn.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
                + "-fx-background-radius: 10px; -fx-font-weight: bold; -fx-font-size: 13px; -fx-cursor: hand;");
            continueBtn.setOnAction(e -> onContinue.run());
        } else {
            continueBtn.setStyle("-fx-background-color: " + SURFACE + "; -fx-text-fill: " + MUTED + "; "
                + "-fx-border-color: " + BORDER + "; -fx-border-radius: 10px; -fx-background-radius: 10px;");
        }

        // Create New Button
        createNewBtn = new Button("➕  Create New Backyard");
        createNewBtn.setPrefSize(320, 42);
        
        String newBtnNormal = "-fx-background-color: " + (hasSavedGarden ? SURFACE : LIME) + "; "
            + "-fx-text-fill: " + (hasSavedGarden ? TEXT : BG) + "; "
            + "-fx-border-color: " + (hasSavedGarden ? BORDER : LIME) + "; "
            + "-fx-border-radius: 10px; -fx-background-radius: 10px; -fx-font-weight: bold; -fx-font-size: 13px; -fx-cursor: hand;";
        
        createNewBtn.setStyle(newBtnNormal);
        createNewBtn.setOnAction(e -> onCreateNew.run());

        buttonBox.getChildren().addAll(continueBtn, createNewBtn);
        KeyboardNavigation.installLinear(buttonBox, KeyCode.UP, KeyCode.DOWN);
        KeyboardNavigation.setDefaultButton(createNewBtn, !hasSavedGarden);
        KeyboardNavigation.setDefaultButton(continueBtn, hasSavedGarden);

        noticeLabel.setWrapText(true);
        noticeLabel.setMaxWidth(420);
        noticeLabel.setStyle("-fx-text-fill: " + AppStyles.ERROR_TEXT + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        noticeLabel.setVisible(false);
        noticeLabel.setManaged(false);
        getChildren().addAll(titleBox, noticeLabel, buttonBox);
    }

    public void showNotice(String message) {
        noticeLabel.setText(message);
        noticeLabel.setVisible(true);
        noticeLabel.setManaged(true);
    }
}