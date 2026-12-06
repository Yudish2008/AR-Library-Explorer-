package com.arlibrary.ui;

import com.arlibrary.books.Book;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Pure-JavaFX HUD panel displaying bibliographic details for a selected book
 * and interactive pickup controls.
 */
public final class BookInformationPanel {

    private final VBox container = new VBox(8);
    private final Rectangle coverSwatch = new Rectangle(34, 46);
    private final Label titleLabel = new Label();
    private final Label authorLabel = new Label();
    private final Label categoryLabel = new Label();
    private final Label metaLabel = new Label();
    private final Label descriptionLabel = new Label();
    private final Label actionHintLabel = new Label();
    private final Button pickupButton = new Button("Pick Up (SPACE)");
    private final Button closeButton = new Button("Close");

    private Runnable onCloseRequested;
    private Runnable onPickupRequested;

    public BookInformationPanel() {
        buildUI();
        hide();
    }

    public VBox getRootNode() {
        return container;
    }

    public void setOnCloseRequested(Runnable onCloseRequested) {
        this.onCloseRequested = onCloseRequested;
    }

    public void setOnPickupRequested(Runnable onPickupRequested) {
        this.onPickupRequested = onPickupRequested;
    }

    public void showBook(Book book, boolean withinPickupRange) {
        if (book == null) {
            hide();
            return;
        }
        coverSwatch.setFill(book.getCoverColor());
        titleLabel.setText(book.getTitle());
        authorLabel.setText("By " + book.getAuthor());
        categoryLabel.setText(book.getCategory().toUpperCase());
        metaLabel.setText(String.format("%s | %d pages | %s",
                book.getId(), book.getPageCount(), book.getCoverDesign()));
        descriptionLabel.setText(book.getDescription());

        pickupButton.setDisable(!withinPickupRange);
        if (withinPickupRange) {
            actionHintLabel.setText("Within reach — press SPACE to pick up this book.");
            actionHintLabel.setTextFill(Color.rgb(154, 224, 168));
        } else {
            actionHintLabel.setText("Walk closer to this shelf and press SPACE to pick up.");
            actionHintLabel.setTextFill(Color.rgb(245, 206, 126));
        }

        container.setVisible(true);
        container.setManaged(true);
    }

    public void hide() {
        container.setVisible(false);
        container.setManaged(false);
    }

    public boolean isShowing() {
        return container.isVisible();
    }

    private void buildUI() {
        container.setPadding(new Insets(16));
        container.setMaxWidth(345);
        container.setMaxHeight(300);
        container.setBackground(new Background(new BackgroundFill(
                Color.rgb(18, 22, 32, 0.90),
                new CornerRadii(12),
                Insets.EMPTY
        )));
        container.setBorder(new Border(new BorderStroke(
                Color.rgb(198, 162, 92, 0.72),
                BorderStrokeStyle.SOLID,
                new CornerRadii(12),
                new BorderWidths(1.2)
        )));

        coverSwatch.setArcWidth(5);
        coverSwatch.setArcHeight(5);
        coverSwatch.setStroke(Color.rgb(235, 214, 168));
        coverSwatch.setStrokeWidth(1.2);

        categoryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        categoryLabel.setTextFill(Color.rgb(245, 204, 118));

        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLabel.setTextFill(Color.rgb(246, 242, 234));
        titleLabel.setWrapText(true);

        authorLabel.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 12));
        authorLabel.setTextFill(Color.rgb(198, 208, 222));

        VBox headerText = new VBox(3, categoryLabel, titleLabel, authorLabel);
        HBox headerRow = new HBox(12, coverSwatch, headerText);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        metaLabel.setFont(Font.font("Consolas", 11));
        metaLabel.setTextFill(Color.rgb(174, 192, 210));
        metaLabel.setWrapText(true);

        descriptionLabel.setFont(Font.font("Segoe UI", 12));
        descriptionLabel.setTextFill(Color.rgb(220, 224, 232));
        descriptionLabel.setWrapText(true);

        actionHintLabel.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        actionHintLabel.setWrapText(true);

        pickupButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        pickupButton.setTextFill(Color.rgb(22, 26, 34));
        pickupButton.setBackground(new Background(new BackgroundFill(
                Color.rgb(228, 186, 102),
                new CornerRadii(6),
                Insets.EMPTY
        )));
        pickupButton.setPadding(new Insets(6, 14, 6, 14));
        pickupButton.setFocusTraversable(false);
        pickupButton.setOnAction(e -> {
            if (onPickupRequested != null) {
                onPickupRequested.run();
            }
        });

        closeButton.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
        closeButton.setTextFill(Color.rgb(240, 240, 244));
        closeButton.setBackground(new Background(new BackgroundFill(
                Color.rgb(58, 66, 84),
                new CornerRadii(6),
                Insets.EMPTY
        )));
        closeButton.setPadding(new Insets(6, 14, 6, 14));
        closeButton.setFocusTraversable(false);
        closeButton.setOnAction(e -> {
            hide();
            if (onCloseRequested != null) {
                onCloseRequested.run();
            }
        });

        HBox footer = new HBox(10, pickupButton, closeButton);
        footer.setAlignment(Pos.CENTER_RIGHT);

        container.getChildren().addAll(headerRow, metaLabel, descriptionLabel, actionHintLabel, footer);
    }
}
