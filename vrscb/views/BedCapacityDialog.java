package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.input.KeyCode;
import vrscb.model.GardenException;

import java.util.function.Consumer;

/**
 * Asks for a bed capacity (FR-4, FR-5). It is used for a new bed and for changing a bed.
 * The text is checked by the model; if it throws a GardenException the message is shown
 * here and the dialog stays open (FR-30, NFR-2, NFR-4).
 */
public class BedCapacityDialog extends VBox {

    private static final String BG = AppStyles.BG;
    private static final String SURFACE = AppStyles.SURFACE;
    private static final String BORDER = AppStyles.BORDER;
    private static final String TEXT = AppStyles.TEXT;
    private static final String MUTED = AppStyles.MUTED;
    private static final String LIME = AppStyles.LIME;

    private final Label titleLabel = new Label();
    private final Label infoLabel = new Label();
    private final TextField capacityField = new TextField();
    private final Label errorLabel = new Label();
    private final Button okBtn = new Button();
    private Consumer<String> onOk = text -> { };

    public BedCapacityDialog(Runnable onCancel) {
        setPrefWidth(400);
        setMaxWidth(400);
        setMinWidth(400);
        setMaxHeight(Region.USE_PREF_SIZE);
        setStyle("-fx-background-color: " + BG + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px; -fx-border-width: 1.5px; "
            + "-fx-effect: " + AppStyles.DIALOG_SHADOW + ";");

        HBox header = new HBox();
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 12px 12px 0 0; "
            + "-fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");
        titleLabel.setTextFill(Color.web(TEXT));
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        header.getChildren().add(titleLabel);

        infoLabel.setWrapText(true);
        infoLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");

        Label fieldLabel = new Label("Capacity (1 - 10 plants):");
        fieldLabel.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 12px;");
        capacityField.setPrefWidth(70);
        capacityField.setStyle("-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 6px; -fx-background-radius: 6px; -fx-alignment: center;");
        capacityField.setOnAction(e -> apply());
        HBox fieldRow = new HBox(10, fieldLabel, capacityField);
        fieldRow.setAlignment(Pos.CENTER_LEFT);

        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ff6b6b; -fx-font-size: 12px;");
        hideError();

        VBox content = new VBox(12, infoLabel, fieldRow, errorLabel);
        content.setPadding(new Insets(16, 20, 16, 20));

        HBox actions = new HBox(10);
        actions.setPadding(new Insets(12, 20, 14, 20));
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setStyle("-fx-border-color: " + BORDER + "; -fx-border-width: 1 0 0 0;");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setPrefSize(84, 30);
        cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> onCancel.run());

        okBtn.setPrefSize(84, 30);
        KeyboardNavigation.setDefaultButton(okBtn, true);
        okBtn.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
            + "-fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
        okBtn.setOnAction(e -> apply());

        actions.getChildren().addAll(cancelBtn, okBtn);
        KeyboardNavigation.installLinear(actions, KeyCode.LEFT, KeyCode.RIGHT);
        getChildren().addAll(header, content, actions);
    }

    /**
     * Prepares the dialog.
     *
     * @param title   the title, for example "Add Bed"
     * @param info    one line of help text
     * @param okText  text of the confirm button
     * @param initial capacity shown in the text field
     * @param handler receives the typed text; it may throw a GardenException to reject it
     */
    public void open(String title, String info, String okText, String initial, Consumer<String> handler) {
        titleLabel.setText(title);
        infoLabel.setText(info);
        okBtn.setText(okText);
        capacityField.setText(initial);
        onOk = handler;
        hideError();
        setVisible(true);
        capacityField.requestFocus();
        capacityField.selectAll();
    }

    private void apply() {
        try {
            onOk.accept(capacityField.getText());
            hideError();
        } catch (GardenException ex) {
            errorLabel.setText(ex.getMessage());
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
