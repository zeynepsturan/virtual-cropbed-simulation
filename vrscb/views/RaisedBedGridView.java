package vrscb.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class RaisedBedGridView extends VBox {

    private final int rows = 3;
    private final int cols = 3;
    private final int cellSize = 60; // Her bir hücrenin boyutu (px)

    public RaisedBedGridView(String bedTitle) {
        setSpacing(10);
        setPadding(new Insets(15));
        setStyle("-fx-background-color: " + AppStyles.BED_FRAME + "; -fx-background-radius: 12px; -fx-padding: 15px;"); // Toprak rengi çerceve

        Label titleLabel = new Label(bedTitle);
        titleLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT + "; -fx-font-weight: bold; -fx-font-size: 14px;");

        GridPane grid = new GridPane();
        grid.setHgap(4);
        grid.setVgap(4);
        grid.setAlignment(Pos.CENTER);

        // 3x3 Top-Down Yatak Matrisi
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                StackPane cell = createCell(r, c);
                grid.add(cell, c, r);
            }
        }

        getChildren().addAll(titleLabel, grid);
    }

    private StackPane createCell(int row, int col) {
        StackPane cell = new StackPane();
        cell.setPrefSize(cellSize, cellSize);

        // Toprak Hücresi Arka Planı
        Rectangle tile = new Rectangle(cellSize, cellSize);
        tile.setFill(Color.web(AppStyles.SOIL)); // Koyu toprak rengi
        tile.setArcWidth(8);
        tile.setArcHeight(8);
        tile.setStroke(Color.web(AppStyles.SOIL_BORDER));

        // İleride buraya bitki resmi (ImageView) gelecek
        Label plantIcon = new Label("🌱"); // Örnek filiz ikonu
        plantIcon.setStyle("-fx-font-size: 24px;");

        cell.getChildren().addAll(tile, plantIcon);

        // Hücreye tıklama olayı
        cell.setOnMouseClicked(e -> {
            System.out.println("Tıklanan hücre: Row " + row + ", Col " + col);
            // Elindeki aktif araca göre (WateringCan, Fertilizer vb.) aksiyon alacak
        });

        // Hover efekti
        cell.setOnMouseEntered(e -> tile.setStroke(Color.web(AppStyles.LIME)));
        cell.setOnMouseExited(e -> tile.setStroke(Color.web(AppStyles.SOIL_BORDER)));

        return cell;
    }
}