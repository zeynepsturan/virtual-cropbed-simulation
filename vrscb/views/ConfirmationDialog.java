package vrscb.views;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.input.KeyCode;

public class ConfirmationDialog extends VBox {

    // ---------- PALET ----------
    private static final String BG = AppStyles.BG;
    private static final String SURFACE = AppStyles.SURFACE;
    private static final String BORDER = AppStyles.BORDER;
    private static final String TEXT = AppStyles.TEXT;
    private static final String LIME = AppStyles.LIME;

    // Colour of risky actions (remove / reset)
    private static final String DANGER_TEXT = AppStyles.ERROR_BORDER;
    private static final String DANGER_BG = AppStyles.ERROR_BG;

    private final Label titleLabel;
    private final Label messageLabel;
    private final Label warningBoxLabel;
    private final Button saveAndExitBtn;
    private final Button actionBtn;
    private final Button cancelBtn;

    private Runnable onConfirmAction;

    public ConfirmationDialog(Runnable onCancel) {
        setPrefWidth(440);
        setMaxWidth(440);
        setMinWidth(440);
        setMaxHeight(Region.USE_PREF_SIZE);

        setStyle("-fx-background-color: " + BG + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px; -fx-border-width: 1.5px; "
            + "-fx-effect: " + AppStyles.DIALOG_SHADOW + ";");

        // --- Header ---
        HBox header = new HBox();
        header.setPadding(new Insets(12, 18, 12, 18));
        header.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 12px 12px 0 0; "
            + "-fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");

        titleLabel = new Label();
        titleLabel.setTextFill(Color.web(TEXT));
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        header.getChildren().add(titleLabel);

        // --- Content (plain message) ---
        messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 13px; -fx-line-spacing: 3;");
        
        // --- Content (red warning box) ---
        warningBoxLabel = new Label();
        warningBoxLabel.setWrapText(true);
        warningBoxLabel.setMaxWidth(Double.MAX_VALUE);
        warningBoxLabel.setPadding(new Insets(10, 14, 10, 14));
        warningBoxLabel.setStyle("-fx-background-color: " + DANGER_BG + "; -fx-text-fill: " + DANGER_TEXT + "; "
            + "-fx-border-color: " + DANGER_TEXT + "; -fx-border-radius: 8px; -fx-background-radius: 8px; "
            + "-fx-font-size: 12px; -fx-font-weight: bold;");

        VBox contentBox = new VBox(10, messageLabel, warningBoxLabel);
        contentBox.setPadding(new Insets(16, 18, 16, 18));

        // --- Alt Butonlar ---
        HBox actions = new HBox(10);
        actions.setPadding(new Insets(10, 18, 14, 18));
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setStyle("-fx-border-color: " + BORDER + "; -fx-border-width: 1 0 0 0;");

        cancelBtn = new Button("Cancel");
        cancelBtn.setPrefSize(84, 30);
        cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> onCancel.run());

        saveAndExitBtn = new Button("Save & Exit");
        saveAndExitBtn.setPrefSize(112, 30);
        saveAndExitBtn.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
            + "-fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
        saveAndExitBtn.setVisible(false);
        saveAndExitBtn.setManaged(false);

        actionBtn = new Button();
        actionBtn.setPrefWidth(136);
        actionBtn.setPrefHeight(30);
        actionBtn.setOnAction(e -> {
            if (onConfirmAction != null) {
                onConfirmAction.run();
            }
        });

        actions.getChildren().addAll(cancelBtn, saveAndExitBtn, actionBtn);
        KeyboardNavigation.installFocusIndicator(cancelBtn);
        KeyboardNavigation.installFocusIndicator(saveAndExitBtn);
        KeyboardNavigation.installFocusIndicator(actionBtn);
        KeyboardNavigation.installLinear(actions, KeyCode.LEFT, KeyCode.RIGHT);

        getChildren().addAll(header, contentBox, actions);
        KeyboardNavigation.setDefaultButton(actionBtn, true);
        visibleProperty().addListener((obs, wasVisible, isVisible) -> {
            if (isVisible) {
                Platform.runLater(() -> {
                    if (isVisible()) {
                        (saveAndExitBtn.isVisible() ? saveAndExitBtn : actionBtn).requestFocus();
                    }
                });
            }
        });
    }

    // Reset simulation confirmation (FR-41)
    public void showResetConfirmation(Runnable onResetConfirm) {
        hideSaveAndExit();
        this.onConfirmAction = onResetConfirm;
        titleLabel.setText("Reset simulation?");
        messageLabel.setText("The clock returns to day 0 and pauses. All plants, pests and the harvest history are removed. Beds and capacities are kept.");
        
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        warningBoxLabel.setVisible(false);
        warningBoxLabel.setManaged(false);

        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);

        actionBtn.setText("Reset");
        actionBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + DANGER_TEXT + "; "
            + "-fx-border-color: " + DANGER_TEXT + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    // Remove bed confirmation (FR-6)
    public void showRemoveBedConfirmation(String bedName, Runnable onRemoveConfirm) {
        hideSaveAndExit();
        this.onConfirmAction = onRemoveConfirm;
        titleLabel.setText("Remove " + bedName + "?");
        messageLabel.setText("The bed, its soil and its plants will be removed. Harvest records are kept in the history.");

        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        warningBoxLabel.setVisible(false);
        warningBoxLabel.setManaged(false);

        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);

        actionBtn.setText("Remove");
        actionBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + DANGER_TEXT + "; "
            + "-fx-border-color: " + DANGER_TEXT + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    // Remove plant confirmation (FR-10); also used for a DEAD plant
    public void showRemovePlantConfirmation(String plantName, String bedName, boolean dead, Runnable onRemoveConfirm) {
        hideSaveAndExit();
        this.onConfirmAction = onRemoveConfirm;
        titleLabel.setText("Remove " + plantName + " from " + bedName + "?");
        messageLabel.setText((dead ? "This plant is dead. " : "")
            + "The plant and its pests will be removed from the bed and its place becomes free. "
            + "Harvest records are kept in the history.");

        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        warningBoxLabel.setVisible(false);
        warningBoxLabel.setManaged(false);

        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);

        actionBtn.setText("Remove");
        actionBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + DANGER_TEXT + "; "
            + "-fx-border-color: " + DANGER_TEXT + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    public void showCreateNewBackyardConfirmation(Runnable onConfirm) {
        hideSaveAndExit();
        this.onConfirmAction = onConfirm;
        titleLabel.setText("Create a new backyard?");
        messageLabel.setText("Creating a new backyard will delete your current backyard and all of its plants and garden data. Are you sure you want to continue?");

        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        warningBoxLabel.setVisible(false);
        warningBoxLabel.setManaged(false);

        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);

        actionBtn.setText("Create New");
        actionBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + DANGER_TEXT + "; "
            + "-fx-border-color: " + DANGER_TEXT + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    public void showExitConfirmation(Runnable onSaveAndExit, Runnable onExit) {
        this.onConfirmAction = onExit;
        titleLabel.setText("Exit simulator?");
        messageLabel.setText("Are you sure you want to leave?");

        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        warningBoxLabel.setVisible(false);
        warningBoxLabel.setManaged(false);

        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);
        saveAndExitBtn.setText("Save & Exit");
        saveAndExitBtn.setOnAction(e -> onSaveAndExit.run());
        saveAndExitBtn.setVisible(true);
        saveAndExitBtn.setManaged(true);
        KeyboardNavigation.setDefaultButton(saveAndExitBtn, true);

        actionBtn.setText("Exit Without Saving");
        KeyboardNavigation.setDefaultButton(actionBtn, false);
        actionBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + DANGER_TEXT + "; "
            + "-fx-border-color: " + DANGER_TEXT + "; -fx-border-radius: 8px; -fx-background-radius: 8px; "
            + "-fx-font-weight: bold; -fx-cursor: hand;");
    }

    public void showSaveError(String message) {
        messageLabel.setText("Could not save the garden. " + message + " You can retry, or exit without saving.");
    }

    // Cannot harvest message (only an OK button)
    public void showCannotHarvestWarning(String plantName, String bedName, int daysLeft, Runnable onOk) {
        hideSaveAndExit();
        this.onConfirmAction = onOk;
        titleLabel.setText("Cannot harvest");
        warningBoxLabel.setText(plantName + " in " + bedName + " is not ready for harvest. It will be mature in " + daysLeft + " days.");

        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
        warningBoxLabel.setVisible(true);
        warningBoxLabel.setManaged(true);

        // Only one button is needed, so Cancel is hidden
        cancelBtn.setVisible(false);
        cancelBtn.setManaged(false);

        actionBtn.setText("OK");
        actionBtn.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
            + "-fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    private void hideSaveAndExit() {
        saveAndExitBtn.setVisible(false);
        saveAndExitBtn.setManaged(false);
        KeyboardNavigation.setDefaultButton(saveAndExitBtn, false);
        KeyboardNavigation.setDefaultButton(actionBtn, true);
    }
}