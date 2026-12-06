package com.arlibrary.ui;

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
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.function.DoubleConsumer;

/**
 * Pure-JavaFX companion settings overlay for typography scale, Day/Night mode,
 * and Low-Graphics performance mode.
 */
public final class SettingsPanel {

    private final VBox container = new VBox(10);
    private final Label fontLabel = new Label("Font Scale: 100%");
    private final Button fontDownBtn = new Button("A-");
    private final Button fontUpBtn = new Button("A+");
    private final Button dayNightBtn = new Button("Mode: Day");
    private final Button lowGfxBtn = new Button("Graphics: High");
    private final Button closeBtn = new Button("Done");

    private double currentFontScale = 1.0;
    private boolean nightMode = false;
    private boolean lowGraphicsMode = false;

    private DoubleConsumer onFontScaleChanged;
    private Runnable onToggleDayNight;
    private Runnable onToggleLowGraphics;

    public SettingsPanel() {
        buildUI();
        hide();
    }

    public VBox getRootNode() {
        return container;
    }

    public void setOnFontScaleChanged(DoubleConsumer onFontScaleChanged) {
        this.onFontScaleChanged = onFontScaleChanged;
    }

    public void setOnToggleDayNight(Runnable onToggleDayNight) {
        this.onToggleDayNight = onToggleDayNight;
    }

    public void setOnToggleLowGraphics(Runnable onToggleLowGraphics) {
        this.onToggleLowGraphics = onToggleLowGraphics;
    }

    public void syncState(double fontScale, boolean nightMode, boolean lowGraphicsMode) {
        this.currentFontScale = fontScale;
        this.nightMode = nightMode;
        this.lowGraphicsMode = lowGraphicsMode;
        fontLabel.setText(String.format("Font Scale: %.0f%%", currentFontScale * 100.0));
        dayNightBtn.setText(nightMode ? "Reading Mode: Night" : "Reading Mode: Day");
        lowGfxBtn.setText(lowGraphicsMode ? "Graphics: Low" : "Graphics: High");
    }

    public void toggleVisible() {
        if (isShowing()) {
            hide();
        } else {
            show();
        }
    }

    public void show() {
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
        container.setMaxWidth(280);
        container.setMaxHeight(220);
        container.setBackground(new Background(new BackgroundFill(
                Color.rgb(18, 22, 32, 0.94),
                new CornerRadii(12),
                Insets.EMPTY
        )));
        container.setBorder(new Border(new BorderStroke(
                Color.rgb(198, 162, 92, 0.72),
                BorderStrokeStyle.SOLID,
                new CornerRadii(12),
                new BorderWidths(1.2)
        )));

        Label header = new Label("Reading Settings");
        header.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        header.setTextFill(Color.rgb(246, 242, 234));

        fontLabel.setFont(Font.font("Segoe UI", 12));
        fontLabel.setTextFill(Color.rgb(212, 220, 230));

        styleBtn(fontDownBtn, Color.rgb(62, 72, 92));
        styleBtn(fontUpBtn, Color.rgb(62, 72, 92));
        styleBtn(dayNightBtn, Color.rgb(54, 78, 108));
        styleBtn(lowGfxBtn, Color.rgb(74, 80, 96));
        styleBtn(closeBtn, Color.rgb(120, 74, 58));

        fontDownBtn.setOnAction(e -> updateFont(-0.08));
        fontUpBtn.setOnAction(e -> updateFont(0.08));
        dayNightBtn.setOnAction(e -> {
            if (onToggleDayNight != null) {
                onToggleDayNight.run();
            }
        });
        lowGfxBtn.setOnAction(e -> {
            if (onToggleLowGraphics != null) {
                onToggleLowGraphics.run();
            }
        });
        closeBtn.setOnAction(e -> hide());

        HBox fontRow = new HBox(10, fontLabel, fontDownBtn, fontUpBtn);
        fontRow.setAlignment(Pos.CENTER_LEFT);

        dayNightBtn.setMaxWidth(Double.MAX_VALUE);
        lowGfxBtn.setMaxWidth(Double.MAX_VALUE);

        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        container.getChildren().addAll(header, fontRow, dayNightBtn, lowGfxBtn, footer);
    }

    private void updateFont(double delta) {
        currentFontScale = Math.max(0.85, Math.min(1.30, currentFontScale + delta));
        fontLabel.setText(String.format("Font Scale: %.0f%%", currentFontScale * 100.0));
        if (onFontScaleChanged != null) {
            onFontScaleChanged.accept(currentFontScale);
        }
    }

    private static void styleBtn(Button btn, Color bg) {
        btn.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
        btn.setTextFill(Color.rgb(245, 245, 248));
        btn.setBackground(new Background(new BackgroundFill(bg, new CornerRadii(6), Insets.EMPTY)));
        btn.setPadding(new Insets(5, 12, 5, 12));
        btn.setFocusTraversable(false);
    }
}
