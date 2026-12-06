package com.arlibrary.ui;

import com.arlibrary.books.Book;
import com.arlibrary.database.ReadingProgressDAO;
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
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.function.Consumer;

/**
 * Pure-JavaFX launch and pause menu overlay providing library entry,
 * SQLite-backed Resume Last Reading, settings access, and exit controls.
 */
public final class MainMenu {

    private final VBox backdrop = new VBox();
    private final VBox card = new VBox(12);
    private final Label titleLabel = new Label("AR Library Explorer & Reading Companion");
    private final Label subtitleLabel = new Label("Interactive JavaFX 3D Library & Page-Turning Reader");
    private final Label resumeInfoLabel = new Label("No saved reading session yet.");

    private final Button startButton = new Button("Enter Library");
    private final Button resumeButton = new Button("Resume Last Book");
    private final Button settingsButton = new Button("Settings");
    private final Button quitButton = new Button("Exit Application");

    private String resumeBookId;
    private Runnable onEnterOrResumeLibrary;
    private Consumer<String> onResumeBook;
    private Runnable onOpenSettings;
    private Runnable onExit;

    public MainMenu() {
        buildUI();
        showWelcome();
    }

    public VBox getRootNode() {
        return backdrop;
    }

    public void setOnEnterOrResumeLibrary(Runnable onEnterOrResumeLibrary) {
        this.onEnterOrResumeLibrary = onEnterOrResumeLibrary;
    }

    public void setOnResumeBook(Consumer<String> onResumeBook) {
        this.onResumeBook = onResumeBook;
    }

    public void setOnOpenSettings(Runnable onOpenSettings) {
        this.onOpenSettings = onOpenSettings;
    }

    public void setOnExit(Runnable onExit) {
        this.onExit = onExit;
    }

    public void setResumeTarget(Book book, ReadingProgressDAO.SavedProgress progress) {
        if (book != null && progress != null) {
            this.resumeBookId = book.getId();
            resumeInfoLabel.setText(String.format(
                    "Last Read: \"%s\" — Page %d / %d",
                    book.getTitle(),
                    progress.currentPage(),
                    book.getPageCount()
            ));
            resumeButton.setDisable(false);
        } else {
            this.resumeBookId = null;
            resumeInfoLabel.setText("Select any book from the 9 bookshelves to begin reading.");
            resumeButton.setDisable(true);
        }
    }

    public void showWelcome() {
        titleLabel.setText("AR Library Explorer & Reading Companion");
        startButton.setText("Enter Library");
        backdrop.setVisible(true);
        backdrop.setManaged(true);
    }

    public void showPause() {
        titleLabel.setText("Simulation Paused");
        startButton.setText("Resume Exploration");
        backdrop.setVisible(true);
        backdrop.setManaged(true);
    }

    public void hide() {
        backdrop.setVisible(false);
        backdrop.setManaged(false);
    }

    public boolean isShowing() {
        return backdrop.isVisible();
    }

    private void buildUI() {
        backdrop.setAlignment(Pos.CENTER);
        backdrop.setBackground(new Background(new BackgroundFill(
                Color.rgb(10, 14, 22, 0.72),
                CornerRadii.EMPTY,
                Insets.EMPTY
        )));

        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(28, 36, 28, 36));
        card.setMaxWidth(450);
        card.setBackground(new Background(new BackgroundFill(
                Color.rgb(18, 22, 32, 0.94),
                new CornerRadii(14),
                Insets.EMPTY
        )));
        card.setBorder(new Border(new BorderStroke(
                Color.rgb(198, 162, 92, 0.80),
                BorderStrokeStyle.SOLID,
                new CornerRadii(14),
                new BorderWidths(1.5)
        )));

        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.rgb(246, 242, 234));
        titleLabel.setWrapText(true);

        subtitleLabel.setFont(Font.font("Segoe UI", 12));
        subtitleLabel.setTextFill(Color.rgb(192, 202, 218));

        resumeInfoLabel.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        resumeInfoLabel.setTextFill(Color.rgb(232, 198, 124));
        resumeInfoLabel.setWrapText(true);

        styleMenuButton(startButton, Color.rgb(54, 114, 78));
        styleMenuButton(resumeButton, Color.rgb(48, 86, 134));
        styleMenuButton(settingsButton, Color.rgb(72, 78, 96));
        styleMenuButton(quitButton, Color.rgb(134, 56, 52));

        startButton.setOnAction(e -> {
            hide();
            if (onEnterOrResumeLibrary != null) {
                onEnterOrResumeLibrary.run();
            }
        });
        resumeButton.setOnAction(e -> {
            if (resumeBookId != null) {
                hide();
                if (onResumeBook != null) {
                    onResumeBook.accept(resumeBookId);
                }
            }
        });
        settingsButton.setOnAction(e -> {
            if (onOpenSettings != null) {
                onOpenSettings.run();
            }
        });
        quitButton.setOnAction(e -> {
            if (onExit != null) {
                onExit.run();
            }
        });

        card.getChildren().addAll(
                titleLabel,
                subtitleLabel,
                resumeInfoLabel,
                startButton,
                resumeButton,
                settingsButton,
                quitButton
        );
        backdrop.getChildren().add(card);
    }

    private static void styleMenuButton(Button button, Color bgColor) {
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPadding(new Insets(10, 18, 10, 18));
        button.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        button.setTextFill(Color.rgb(245, 245, 248));
        button.setBackground(new Background(new BackgroundFill(bgColor, new CornerRadii(8), Insets.EMPTY)));
        button.setFocusTraversable(false);
    }
}
