package com.arlibrary.ui;

import com.arlibrary.reading.BookmarkManager;
import com.arlibrary.reading.PageContentRenderer;
import com.arlibrary.reading.ReadingController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Pure-JavaFX Reading Companion dock shown while reading an open 3D book.
 * Provides chapter navigation, bookmarks, reading progress, timer, settings toggle,
 * and secondary Prev/Next 3D page-turn buttons.
 */
public final class ReadingPanel {

    private final VBox container = new VBox(8);
    private final Label bookTitleLabel = new Label();
    private final Label pageStatusLabel = new Label();
    private final Label timerLabel = new Label("00:00");
    private final ProgressBar progressBar = new ProgressBar(0.0);

    private final Button prevButton = new Button("< Prev");
    private final Button nextButton = new Button("Next >");
    private final Button bookmarkButton = new Button("Bookmark");
    private final Button settingsButton = new Button("Settings");
    private final Button standUpButton = new Button("Stand Up (E)");

    private final ComboBox<PageContentRenderer.ChapterInfo> chapterCombo = new ComboBox<>();
    private final ComboBox<BookmarkManager.BookmarkEntry> bookmarkCombo = new ComboBox<>();

    private ReadingController readingController;
    private Runnable onToggleSettings;
    private Runnable onStandUpRequested;
    private boolean updatingCombos = false;

    public ReadingPanel() {
        buildUI();
        hide();
    }

    public VBox getRootNode() {
        return container;
    }

    public void setReadingController(ReadingController readingController) {
        this.readingController = readingController;
    }

    public void setOnToggleSettings(Runnable onToggleSettings) {
        this.onToggleSettings = onToggleSettings;
    }

    public void setOnStandUpRequested(Runnable onStandUpRequested) {
        this.onStandUpRequested = onStandUpRequested;
    }

    public void show() {
        refresh();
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

    public void refreshTimerOnly() {
        if (readingController != null && readingController.isReadingActive()) {
            timerLabel.setText("Time: " + readingController.getFormattedReadingTime());
        }
    }

    public void refresh() {
        if (readingController == null || !readingController.isReadingActive()) {
            return;
        }
        var book = readingController.getActiveBook();
        int leftPage = readingController.getCurrentLeftPage();
        int rightPage = readingController.getCurrentRightPage();
        double fraction = readingController.getCompletionFraction();

        bookTitleLabel.setText(book.getTitle() + " — " + book.getAuthor());
        pageStatusLabel.setText(String.format("Spread %d-%d / %d (%.0f%%)",
                leftPage, Math.min(rightPage, book.getPageCount()), book.getPageCount(), fraction * 100.0));
        progressBar.setProgress(fraction);
        timerLabel.setText("Time: " + readingController.getFormattedReadingTime());

        boolean marked = readingController.isCurrentSpreadBookmarked();
        bookmarkButton.setText(marked ? "Bookmarked *" : "Bookmark");
        bookmarkButton.setBackground(new Background(new BackgroundFill(
                marked ? Color.rgb(198, 134, 48) : Color.rgb(54, 64, 82),
                new CornerRadii(6),
                Insets.EMPTY
        )));

        updatingCombos = true;
        chapterCombo.getItems().setAll(readingController.getActiveChapters());
        bookmarkCombo.getItems().setAll(readingController.getActiveBookmarks());
        updatingCombos = false;
    }

    private void buildUI() {
        container.setPadding(new Insets(12, 16, 12, 16));
        container.setMaxWidth(920);
        container.setMaxHeight(104);
        container.setBackground(new Background(new BackgroundFill(
                Color.rgb(16, 20, 30, 0.88),
                new CornerRadii(12),
                Insets.EMPTY
        )));
        container.setBorder(new Border(new BorderStroke(
                Color.rgb(198, 162, 92, 0.72),
                BorderStrokeStyle.SOLID,
                new CornerRadii(12),
                new BorderWidths(1.2)
        )));

        bookTitleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        bookTitleLabel.setTextFill(Color.rgb(246, 242, 234));

        pageStatusLabel.setFont(Font.font("Consolas", 12));
        pageStatusLabel.setTextFill(Color.rgb(188, 224, 198));

        timerLabel.setFont(Font.font("Consolas", 12));
        timerLabel.setTextFill(Color.rgb(235, 206, 146));

        progressBar.setPrefWidth(160);
        progressBar.setPrefHeight(10);

        Region spacerTop = new Region();
        HBox.setHgrow(spacerTop, Priority.ALWAYS);

        HBox topRow = new HBox(14, bookTitleLabel, spacerTop, pageStatusLabel, progressBar, timerLabel);
        topRow.setAlignment(Pos.CENTER_LEFT);

        styleActionButton(prevButton, Color.rgb(62, 72, 94));
        styleActionButton(nextButton, Color.rgb(62, 72, 94));
        styleActionButton(bookmarkButton, Color.rgb(54, 64, 82));
        styleActionButton(settingsButton, Color.rgb(74, 82, 102));
        styleActionButton(standUpButton, Color.rgb(138, 62, 54));

        prevButton.setOnAction(e -> {
            if (readingController != null) {
                readingController.previousPage();
            }
        });
        nextButton.setOnAction(e -> {
            if (readingController != null) {
                readingController.nextPage();
            }
        });
        bookmarkButton.setOnAction(e -> {
            if (readingController != null) {
                readingController.toggleCurrentBookmark();
            }
        });
        settingsButton.setOnAction(e -> {
            if (onToggleSettings != null) {
                onToggleSettings.run();
            }
        });
        standUpButton.setOnAction(e -> {
            if (onStandUpRequested != null) {
                onStandUpRequested.run();
            }
        });

        chapterCombo.setPromptText("Chapters...");
        chapterCombo.setPrefWidth(210);
        chapterCombo.setFocusTraversable(false);
        chapterCombo.setOnAction(e -> {
            if (!updatingCombos && readingController != null && chapterCombo.getValue() != null) {
                readingController.jumpToChapter(chapterCombo.getValue());
            }
        });

        bookmarkCombo.setPromptText("Bookmarks...");
        bookmarkCombo.setPrefWidth(185);
        bookmarkCombo.setFocusTraversable(false);
        bookmarkCombo.setOnAction(e -> {
            if (!updatingCombos && readingController != null && bookmarkCombo.getValue() != null) {
                readingController.jumpToPage(bookmarkCombo.getValue().pageNumber());
            }
        });

        Region spacerBottom = new Region();
        HBox.setHgrow(spacerBottom, Priority.ALWAYS);

        HBox controlsRow = new HBox(
                8,
                prevButton, nextButton,
                chapterCombo, bookmarkButton, bookmarkCombo,
                spacerBottom,
                settingsButton, standUpButton
        );
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        container.getChildren().addAll(topRow, controlsRow);
    }

    private static void styleActionButton(Button btn, Color bg) {
        btn.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
        btn.setTextFill(Color.rgb(245, 245, 248));
        btn.setBackground(new Background(new BackgroundFill(bg, new CornerRadii(6), Insets.EMPTY)));
        btn.setPadding(new Insets(5, 11, 5, 11));
        btn.setFocusTraversable(false);
    }
}
