package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import vrscb.model.GardenException;

public class WeatherSettingsDialog extends VBox {

    // ---------- PALET ----------
    private static final String BG = AppStyles.BG;
    private static final String SURFACE = AppStyles.SURFACE;
    private static final String BORDER = AppStyles.BORDER;
    private static final String TEXT = AppStyles.TEXT;
    private static final String MUTED = AppStyles.MUTED;
    private static final String LIME = AppStyles.LIME;

    private final Slider sunnySlider;
    private final Slider cloudySlider;
    private final Slider rainySlider;

    private final Label sunnyValLabel;
    private final Label cloudyValLabel;
    private final Label rainyValLabel;
    private final Label totalLabel;

    private final TextField tempOffsetField;
    private final Label errorLabel;

    /**
     * Called when the Gardener presses Apply. The handler stores the values in the model and may
     * throw a GardenException; its message is shown in the dialog and the dialog stays open (FR-30).
     */
    public interface WeatherApplyHandler {
        void onApply(int sunny, int cloudy, int rainy, String tempOffsetText);
    }

    public WeatherSettingsDialog(Runnable onCancel, WeatherApplyHandler onApply) {
        setPrefWidth(480);
        setMaxWidth(480);
        setMinWidth(480);
        setMaxHeight(Region.USE_PREF_SIZE);

        setStyle("-fx-background-color: " + BG + "; -fx-background-radius: 14px; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 14px; -fx-border-width: 1.5px; "
            + "-fx-effect: " + AppStyles.DIALOG_SHADOW + ";");

        // --- Header ---
        HBox header = new HBox();
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 12px 12px 0 0; "
            + "-fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");

        Label titleLabel = new Label("Weather settings");
        titleLabel.setTextFill(Color.web(TEXT));
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        header.getChildren().add(titleLabel);

        // --- Content ---
        VBox content = new VBox(14);
        content.setPadding(new Insets(16, 20, 16, 20));

        // Sunny
        sunnySlider = createStyledSlider(40);
        sunnyValLabel = createValLabel("40 %");
        HBox sunnyRow = createWeatherRow("☀  Sunny", sunnySlider, sunnyValLabel);

        // Cloudy
        cloudySlider = createStyledSlider(35);
        cloudyValLabel = createValLabel("35 %");
        HBox cloudyRow = createWeatherRow("☁  Cloudy", cloudySlider, cloudyValLabel);

        // Rainy
        rainySlider = createStyledSlider(25);
        rainyValLabel = createValLabel("25 %");
        HBox rainyRow = createWeatherRow("🌧  Rainy", rainySlider, rainyValLabel);

        // Live percentage totals
        sunnySlider.valueProperty().addListener((o, oldV, newV) -> updateTotals());
        cloudySlider.valueProperty().addListener((o, oldV, newV) -> updateTotals());
        rainySlider.valueProperty().addListener((o, oldV, newV) -> updateTotals());

        // Total Label
        totalLabel = new Label("Total: 100 %  (if the total is not 100, the values are scaled proportionally)");
        totalLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 11px;");
        totalLabel.setWrapText(true);

        // Temperature Offset Row
        Label tempLabel = new Label("Temperature offset:");
        tempLabel.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 12px;");

        tempOffsetField = new TextField("+0 °C");
        tempOffsetField.setPrefWidth(70);
        tempOffsetField.setStyle("-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 6px; -fx-background-radius: 6px; -fx-alignment: center;");

        Label rangeLabel = new Label(String.format(java.util.Locale.ROOT, "allowed range %+.0f °C ... %+.0f °C",
            vrscb.model.Config.TEMPERATURE_OFFSET_MIN, vrscb.model.Config.TEMPERATURE_OFFSET_MAX));
        rangeLabel.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 11px;");

        HBox tempBox = new HBox(10, tempLabel, tempOffsetField, rangeLabel);
        tempBox.setAlignment(Pos.CENTER_LEFT);

        // What the offset means: the temperatures it gives and when they harm the plants (FR-32, FR-34)
        temperatureInfo = new Label();
        temperatureInfo.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 11px;");
        temperatureInfo.setWrapText(true);
        tempOffsetField.textProperty().addListener((o, oldV, newV) -> updateTemperatureInfo());
        updateTemperatureInfo();

        errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ff6b6b; -fx-font-size: 12px;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        content.getChildren().addAll(sunnyRow, cloudyRow, rainyRow, totalLabel, tempBox, temperatureInfo, errorLabel);

        // --- Actions ---
        HBox actions = new HBox(10);
        actions.setPadding(new Insets(12, 20, 14, 20));
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setStyle("-fx-border-color: " + BORDER + "; -fx-border-width: 1 0 0 0;");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setPrefSize(84, 30);
        cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> onCancel.run());

        Button applyBtn = new Button("Apply");
        applyBtn.setPrefSize(84, 30);
        KeyboardNavigation.setDefaultButton(applyBtn, true);
        applyBtn.setStyle("-fx-background-color: " + LIME + "; -fx-text-fill: " + BG + "; "
            + "-fx-background-radius: 8px; -fx-font-weight: bold; -fx-cursor: hand;");
        tempOffsetField.setOnAction(e -> applyBtn.fire());
        applyBtn.setOnAction(e -> {
            int s = (int) sunnySlider.getValue();
            int c = (int) cloudySlider.getValue();
            int r = (int) rainySlider.getValue();
            try {
                onApply.onApply(s, c, r, tempOffsetField.getText());
                hideError();
            } catch (GardenException ex) {
                showError(ex.getMessage());
            }
        });

        actions.getChildren().addAll(cancelBtn, applyBtn);
        KeyboardNavigation.installLinear(actions, javafx.scene.input.KeyCode.LEFT, javafx.scene.input.KeyCode.RIGHT);

        getChildren().addAll(header, content, actions);
    }

    private Label temperatureInfo;

    /** Shows the temperatures of each weather type with the offset in the field. */
    private void updateTemperatureInfo() {
        double offset;
        try {
            offset = vrscb.model.ControlPanel.parseTemperatureOffset(tempOffsetField.getText());
            if (offset < vrscb.model.Config.TEMPERATURE_OFFSET_MIN || offset > vrscb.model.Config.TEMPERATURE_OFFSET_MAX) {
                throw new IllegalArgumentException("offset out of range");
            }
        } catch (RuntimeException e) {
            temperatureInfo.setText("Enter an offset between "
                + String.format(java.util.Locale.ROOT, "%+.0f and %+.0f °C.",
                    vrscb.model.Config.TEMPERATURE_OFFSET_MIN, vrscb.model.Config.TEMPERATURE_OFFSET_MAX));
            return;
        }
        StringBuilder text = new StringBuilder("With this offset:");
        for (vrscb.model.WeatherType type : vrscb.model.WeatherType.values()) {
            text.append(String.format(java.util.Locale.ROOT, "  %s %.0f to %.0f °C,", type.getDisplayName().toLowerCase(java.util.Locale.ROOT),
                type.getMinTemperature() + offset, type.getMaxTemperature() + offset));
        }
        text.setLength(text.length() - 1);
        text.append(String.format(java.util.Locale.ROOT,
            ".%nFrost %.0f °C or colder and extreme heat %.0f °C or hotter harm every plant; "
                + "a cold snap (%.0f °C or colder) harms fruiting plants, a heat wave (%.0f °C or hotter) leafy plants.",
            vrscb.model.Config.FROST_THRESHOLD, vrscb.model.Config.EXTREME_HEAT_THRESHOLD,
            vrscb.model.Config.COLD_SNAP_THRESHOLD, vrscb.model.Config.HEAT_WAVE_THRESHOLD));
        temperatureInfo.setText(text.toString());
    }

    private void updateTotals() {
        int s = (int) sunnySlider.getValue();
        int c = (int) cloudySlider.getValue();
        int r = (int) rainySlider.getValue();

        sunnyValLabel.setText(s + " %");
        cloudyValLabel.setText(c + " %");
        rainyValLabel.setText(r + " %");

        int sum = s + c + r;
        totalLabel.setText("Total: " + sum + " %  (if the total is not 100, the values are scaled proportionally)");
    }

    private HBox createWeatherRow(String name, Slider slider, Label valLabel) {
        Label nameLbl = new Label(name);
        nameLbl.setPrefWidth(90);
        nameLbl.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 13px; -fx-font-weight: bold;");

        HBox row = new HBox(10, nameLbl, slider, valLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(slider, Priority.ALWAYS);
        return row;
    }

    private Slider createStyledSlider(double initialVal) {
        Slider slider = new Slider(0, 100, initialVal);
        slider.setStyle("-fx-accent: " + LIME + ";");
        return slider;
    }

    private Label createValLabel(String text) {
        Label l = new Label(text);
        l.setPrefWidth(45);
        l.setAlignment(Pos.CENTER_RIGHT);
        l.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-weight: bold; -fx-font-size: 13px;");
        return l;
    }

    /** Shows the stored settings (called every time the dialog is opened). */
    public void setValues(int sunny, int cloudy, int rainy, double tempOffset) {
        sunnySlider.setValue(sunny);
        cloudySlider.setValue(cloudy);
        rainySlider.setValue(rainy);
        String number = tempOffset == Math.rint(tempOffset)
            ? String.valueOf((long) tempOffset) : String.valueOf(tempOffset);
        tempOffsetField.setText((tempOffset > 0 ? "+" : "") + number + " °C");
        updateTotals();
        hideError();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}