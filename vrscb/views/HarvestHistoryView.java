package vrscb.views;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import vrscb.model.HarvestRecord;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The harvest history of the backyard (FR-52): every harvest and the total actual yield. */
public class HarvestHistoryView extends BorderPane {

    // ---------- PALET ----------
    private static final String BG        = "#1c1a1b";
    private static final String BG_DEEP   = "#151314";
    private static final String SURFACE   = "#262324";
    private static final String SURFACE_2 = "#2f2b2d";
    private static final String BORDER    = "#3a3638";
    private static final String TEXT      = "#ffffff";
    private static final String MUTED     = "#9a9496";
    private static final String LIME      = "#ccf231";
    private static final String AMBER     = "#f5c76a";

    private final TableView<HarvestRecord> table;
    private final ObservableList<HarvestRecord> records = FXCollections.observableArrayList();
    private final Label totalYieldLabel;
    private final Map<String, Image> speciesIcons = new HashMap<>();

    public HarvestHistoryView(Runnable onBackToGarden) {
        setStyle("-fx-background-color: " + BG_DEEP + ";");
        setPadding(new Insets(24));

        // --- Top bar ---
        Button backBtn = new Button("← Back to garden");
        backBtn.setPrefHeight(32);
        backBtn.setStyle("-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT + "; "
            + "-fx-border-color: " + BORDER + "; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand; -fx-font-weight: bold;");
        backBtn.setOnAction(e -> onBackToGarden.run());

        Label title = new Label("Harvest History");
        title.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 20px; -fx-font-weight: bold;");

        Region sp1 = new Region();
        HBox.setHgrow(sp1, Priority.ALWAYS);

        Label statusTag = new Label("Status view");
        statusTag.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");

        HBox topBar = new HBox(16, backBtn, title, sp1, statusTag);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(0, 0, 18, 0));
        setTop(topBar);

        // --- Table columns ---
        table = new TableView<>();
        table.setMaxWidth(820);
        table.setPrefWidth(820);
        table.setFixedCellSize(48);
        table.setPrefHeight(288);
        table.setMaxHeight(288);
        table.setPlaceholder(new Label("No harvest records yet"));

        // The columns fill the whole width (no empty column on the right)
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.setStyle(
            "-fx-background-color: " + SURFACE + "; "
                + "-fx-control-inner-background: " + SURFACE + "; "
                + "-fx-border-color: " + BORDER + "; "
                + "-fx-border-radius: 12px 12px 0 0; "
                + "-fx-background-radius: 12px 12px 0 0; "
                + "-fx-table-cell-border-color: " + BORDER + "; "
                + "-fx-cell-size: 48px; "
                + "-fx-font-size: 14px; "
                + "-fx-selection-bar: #465322; "
                + "-fx-selection-bar-non-focused: #3a4227;"
        );

        TableColumn<HarvestRecord, Integer> colId = new TableColumn<>("#");
        colId.setCellValueFactory(cell -> new SimpleObjectProperty<>(numberOf(cell.getValue())));
        colId.setMinWidth(58);
        colId.setPrefWidth(58);
        colId.setStyle("-fx-alignment: CENTER;");

        TableColumn<HarvestRecord, String> colSpecies = new TableColumn<>("Species");
        colSpecies.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().plantName()));
        colSpecies.setMinWidth(190);
        colSpecies.setPrefWidth(220);
        colSpecies.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                ImageView icon = new ImageView(speciesIcon(item));
                icon.setFitWidth(34);
                icon.setFitHeight(34);
                icon.setPreserveRatio(true);

                Label name = new Label(item);
                name.setStyle("-fx-text-fill: " + TEXT + "; -fx-font-size: 15px; -fx-font-weight: bold;");
                HBox content = new HBox(12, icon, name);
                content.setAlignment(Pos.CENTER_LEFT);
                setText(null);
                setGraphic(content);
            }
        });

        TableColumn<HarvestRecord, Integer> colDay = new TableColumn<>("Harvest day");
        colDay.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().day()));
        colDay.setMinWidth(125);
        colDay.setPrefWidth(140);
        colDay.setStyle("-fx-alignment: CENTER;");
        colDay.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.toString());
                    setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
                }
            }
        });

        TableColumn<HarvestRecord, Double> colExp = new TableColumn<>("Expected (kg)");
        colExp.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().expectedYieldKg()));
        colExp.setMinWidth(150);
        colExp.setPrefWidth(170);
        colExp.setStyle("-fx-alignment: CENTER;");
        colExp.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format(Locale.ROOT, "%.2f", item));
                    setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
                }
            }
        });

        TableColumn<HarvestRecord, Double> colAct = new TableColumn<>("Actual (kg)");
        colAct.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().yieldKg()));
        colAct.setMinWidth(140);
        colAct.setPrefWidth(160);
        colAct.setStyle("-fx-alignment: CENTER;");
        colAct.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format(Locale.ROOT, "%.2f", item));
                    setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
                }
            }
        });

        TableColumn<HarvestRecord, Double> colEff = new TableColumn<>("Efficiency");
        colEff.setCellValueFactory(cell -> {
            HarvestRecord record = cell.getValue();
            double efficiency = record.expectedYieldKg() <= 0 ? 0 : record.yieldKg() / record.expectedYieldKg() * 100.0;
            return new SimpleObjectProperty<>(efficiency);
        });
        colEff.setMinWidth(140);
        colEff.setPrefWidth(160);
        colEff.setStyle("-fx-alignment: CENTER;");
        colEff.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format(Locale.ROOT, "%.1f %%", item));
                    if (item >= 100.0) {
                        setStyle("-fx-text-fill: " + LIME + "; -fx-font-weight: bold; -fx-alignment: CENTER;");
                    } else {
                        setStyle("-fx-text-fill: " + AMBER + "; -fx-font-weight: bold; -fx-alignment: CENTER;");
                    }
                }
            }
        });

        table.getColumns().addAll(colId, colSpecies, colDay, colExp, colAct, colEff);
        table.setItems(records);

        // Row background and cell styles
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(HarvestRecord item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("-fx-background-color: transparent;");
                } else {
                    String rowColor = getIndex() % 2 == 0 ? SURFACE : SURFACE_2;
                    setStyle("-fx-background-color: " + rowColor + "; -fx-text-fill: " + TEXT + "; "
                        + "-fx-border-color: " + BORDER + "; -fx-border-width: 0 0 1 0;");
                }
            }
        });

        // --- Total bar ---
        totalYieldLabel = new Label("Total actual yield: 0.00 kg");
        totalYieldLabel.setStyle("-fx-text-fill: " + LIME + "; -fx-font-size: 16px; -fx-font-weight: bold;");

        HBox footer = new HBox(totalYieldLabel);
        footer.setMaxWidth(Double.MAX_VALUE);
        footer.setPrefWidth(820);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(12, 20, 12, 20));
        footer.setStyle("-fx-background-color: " + SURFACE + "; -fx-border-color: " + BORDER + "; "
            + "-fx-border-width: 1 1 1 1; -fx-border-radius: 0 0 12 12; -fx-background-radius: 0 0 12 12;");

        VBox centerCard = new VBox(table, footer);
        centerCard.setMaxWidth(820);
        centerCard.setPrefWidth(820);
        centerCard.setAlignment(Pos.TOP_CENTER);
        setCenter(centerCard);
    }

    private Image speciesIcon(String plantName) {
        return speciesIcons.computeIfAbsent(plantName, name -> {
            String iconName = name.toLowerCase(Locale.ROOT) + "_icon.png";
            File iconFile = AppAsset.resolve("assets/" + iconName);
            if (!iconFile.isFile()) {
                throw new IllegalStateException("Plant icon not found: " + iconFile.getAbsolutePath());
            }

            Image image = new Image(iconFile.toURI().toString());
            if (image.isError()) {
                throw new IllegalStateException("Unable to load plant icon: " + iconFile.getAbsolutePath(), image.getException());
            }
            return image;
        });
    }

    /**
     * The number of the record in the history, starting at 1. Two harvests can have the same values
     * (a record is compared by its values), so the record itself is searched, not an equal one.
     */
    private int numberOf(HarvestRecord record) {
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i) == record) {
                return i + 1;
            }
        }
        return 0;
    }

    /** Shows the records of the model, oldest first, and their total (FR-52). */
    public void setRecords(List<HarvestRecord> history) {
        records.setAll(history);
        double sum = 0;
        for (HarvestRecord record : history) {
            sum += record.yieldKg();
        }
        totalYieldLabel.setText(String.format(Locale.ROOT, "Total actual yield: %.2f kg", sum));
    }

}