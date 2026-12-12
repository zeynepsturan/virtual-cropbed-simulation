package vrscb.views;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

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

    public static class HarvestRecord {
        private final int id;
        private final String species;
        private final int harvestDay;
        private final double expectedYield;
        private final double actualYield;

        public HarvestRecord(int id, String species, int harvestDay, double expectedYield, double actualYield) {
            this.id = id;
            this.species = species;
            this.harvestDay = harvestDay;
            this.expectedYield = expectedYield;
            this.actualYield = actualYield;
        }

        public int getId() { return id; }
        public String getSpecies() { return species; }
        public int getHarvestDay() { return harvestDay; }
        public double getExpectedYield() { return expectedYield; }
        public double getActualYield() { return actualYield; }
        
        public double getEfficiency() {
            if (expectedYield <= 0) return 0;
            return (actualYield / expectedYield) * 100.0;
        }
    }

    private final TableView<HarvestRecord> table;
    private final ObservableList<HarvestRecord> records = FXCollections.observableArrayList();
    private final Label totalYieldLabel;

    public HarvestHistoryView(Runnable onBackToGarden) {
        setStyle("-fx-background-color: " + BG_DEEP + ";");
        setPadding(new Insets(24));

        // --- Üst Bar ---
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

        // --- Tablo Tanımları ---
        table = new TableView<>();
        table.setMaxWidth(820);
        table.setPrefWidth(820);

        // Sütunların alanı tam olarak doldurmasını sağlar (Sağdaki hayalet sütunu yok eder)
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Koyu Tema Tablo ve Başlık CSS Stili
        table.setStyle(
            "-fx-background-color: " + SURFACE + "; " +
            "-fx-control-inner-background: " + SURFACE + "; " +
            "-fx-border-color: " + BORDER + "; " +
            "-fx-border-radius: 12px 12px 0 0; " +
            "-fx-background-radius: 12px 12px 0 0; " +
            "-fx-table-cell-border-color: " + BORDER + ";"
        );

        TableColumn<HarvestRecord, Integer> colId = new TableColumn<>("#");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setMaxWidth(50);
        colId.setMinWidth(50);
        colId.setStyle("-fx-alignment: CENTER;");

        TableColumn<HarvestRecord, String> colSpecies = new TableColumn<>("Species");
        colSpecies.setCellValueFactory(new PropertyValueFactory<>("species"));

        TableColumn<HarvestRecord, Integer> colDay = new TableColumn<>("Harvest day");
        colDay.setCellValueFactory(new PropertyValueFactory<>("harvestDay"));
        colDay.setStyle("-fx-alignment: CENTER;");

        TableColumn<HarvestRecord, Double> colExp = new TableColumn<>("Expected (kg)");
        colExp.setCellValueFactory(new PropertyValueFactory<>("expectedYield"));
        colExp.setStyle("-fx-alignment: CENTER-RIGHT;");
        colExp.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.2f", item));
            }
        });

        TableColumn<HarvestRecord, Double> colAct = new TableColumn<>("Actual (kg)");
        colAct.setCellValueFactory(new PropertyValueFactory<>("actualYield"));
        colAct.setStyle("-fx-alignment: CENTER-RIGHT;");
        colAct.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.2f", item));
            }
        });

        TableColumn<HarvestRecord, Double> colEff = new TableColumn<>("Efficiency");
        colEff.setCellValueFactory(new PropertyValueFactory<>("efficiency"));
        colEff.setStyle("-fx-alignment: CENTER;");
        colEff.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("%.1f %%", item));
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

        // Satırların arka planı ve hücre stilleri
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(HarvestRecord item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("-fx-background-color: transparent;");
                } else {
                    setStyle("-fx-background-color: " + SURFACE + "; -fx-text-fill: " + TEXT + ";");
                }
            }
        });

        // --- Alt Toplam Barı ---
        totalYieldLabel = new Label("Total actual yield: 0.00 kg");
        totalYieldLabel.setStyle("-fx-text-fill: " + LIME + "; -fx-font-size: 13px; -fx-font-weight: bold;");

        HBox footer = new HBox(totalYieldLabel);
        footer.setMaxWidth(820);
        footer.setPrefWidth(820);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(12, 20, 12, 20));
        footer.setStyle("-fx-background-color: " + SURFACE + "; -fx-border-color: " + BORDER + "; "
            + "-fx-border-width: 1 1 1 1; -fx-border-radius: 0 0 12 12; -fx-background-radius: 0 0 12 12;");

        VBox centerCard = new VBox(table, footer);
        centerCard.setAlignment(Pos.TOP_CENTER);
        VBox.setVgrow(table, Priority.ALWAYS);
        setCenter(centerCard);

        // Örnek Başlangıç Verisi
        addRecord("Carrot", 75, 0.06, 0.06);
    }

    public void addRecord(String species, int harvestDay, double expected, double actual) {
        int nextId = records.size() + 1;
        records.add(new HarvestRecord(nextId, species, harvestDay, expected, actual));
        updateTotal();
    }

    private void updateTotal() {
        double sum = records.stream().mapToDouble(HarvestRecord::getActualYield).sum();
        totalYieldLabel.setText(String.format("Total actual yield: %.2f kg", sum));
    }
}