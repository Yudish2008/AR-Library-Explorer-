package com.arlibrary.pageengine;

import com.arlibrary.books.Book;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Generates and caches high-contrast parchment page textures in pure JavaFX
 * for resting and turning 3D pages (supporting both Day and Night paper palettes).
 */
public final class PageTextureManager {

    private static final int TEX_WIDTH = 512;
    private static final int TEX_HEIGHT = 720;

    private final Map<String, Image> pageCache = new HashMap<>();
    private boolean nightMode = false;
    private double fontScale = 1.0;

    public boolean isNightMode() {
        return nightMode;
    }

    public void setNightMode(boolean nightMode) {
        if (this.nightMode != nightMode) {
            this.nightMode = nightMode;
            pageCache.clear();
        }
    }

    public double getFontScale() {
        return fontScale;
    }

    public void setFontScale(double fontScale) {
        double clamped = Math.max(0.8, Math.min(1.35, fontScale));
        if (Math.abs(this.fontScale - clamped) > 0.01) {
            this.fontScale = clamped;
            pageCache.clear();
        }
    }

    public void clearCache() {
        pageCache.clear();
    }

    public Image getPageTexture(Book book, int pageNumber, String chapterTitle, String bodyText, boolean leftSide) {
        String bookId = (book != null) ? book.getId() : "DEFAULT";
        String key = bookId + "#" + pageNumber + "#" + leftSide + "#" + nightMode + "#" + String.format("%.2f", fontScale);
        return pageCache.computeIfAbsent(key, k -> renderPageImage(book, pageNumber, chapterTitle, bodyText, leftSide));
    }

    private Image renderPageImage(Book book, int pageNumber, String chapterTitle, String bodyText, boolean leftSide) {
        Canvas canvas = new Canvas(TEX_WIDTH, TEX_HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Color paper = nightMode ? Color.rgb(34, 38, 48) : Color.rgb(250, 245, 232);
        Color gutter = nightMode ? Color.rgb(22, 25, 34) : Color.rgb(222, 214, 194);
        Color ink = nightMode ? Color.rgb(228, 224, 212) : Color.rgb(42, 38, 34);
        Color mutedInk = nightMode ? Color.rgb(160, 166, 178) : Color.rgb(112, 102, 90);
        Color accent = nightMode ? Color.rgb(218, 178, 102) : Color.rgb(128, 52, 42);

        gc.setFill(paper);
        gc.fillRect(0, 0, TEX_WIDTH, TEX_HEIGHT);

        // Subtle spine gutter shading
        int gutterBands = 28;
        for (int i = 0; i < gutterBands; i++) {
            double t = (double) i / gutterBands;
            gc.setFill(gutter.interpolate(paper, t));
            double x = leftSide ? (TEX_WIDTH - i - 1) : i;
            gc.fillRect(x, 0, 1.5, TEX_HEIGHT);
        }

        // Fine editorial border line
        gc.setStroke(mutedInk.deriveColor(0, 1, 1, 0.28));
        gc.setLineWidth(1.0);
        gc.strokeRect(24, 24, TEX_WIDTH - 48, TEX_HEIGHT - 48);

        double marginLeft = leftSide ? 42 : 48;
        double contentWidth = TEX_WIDTH - 90;

        // Running header
        String header = (book != null) ? book.getTitle() : "AR Library Reader";
        gc.setFill(mutedInk);
        gc.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        gc.setTextAlign(leftSide ? TextAlignment.LEFT : TextAlignment.RIGHT);
        gc.fillText(header, leftSide ? marginLeft : (TEX_WIDTH - 42), 50);

        // Chapter heading when present
        double cursorY = 92;
        if (chapterTitle != null && !chapterTitle.isBlank()) {
            gc.setFill(accent);
            gc.setFont(Font.font("Georgia", FontWeight.BOLD, 19 * fontScale));
            gc.setTextAlign(TextAlignment.LEFT);
            gc.fillText(chapterTitle, marginLeft, cursorY);
            cursorY += 12;
            gc.setStroke(accent.deriveColor(0, 1, 1, 0.45));
            gc.strokeLine(marginLeft, cursorY, marginLeft + contentWidth * 0.55, cursorY);
            cursorY += 28;
        }

        // Body text with simple word wrapping
        gc.setFill(ink);
        double fontSize = 15.0 * fontScale;
        gc.setFont(Font.font("Georgia", FontWeight.NORMAL, fontSize));
        gc.setTextAlign(TextAlignment.LEFT);
        double lineHeight = fontSize * 1.48;

        String[] paragraphs = (bodyText != null ? bodyText : "").split("\n");
        for (String paragraph : paragraphs) {
            cursorY = drawWrappedParagraph(gc, paragraph.trim(), marginLeft, cursorY, contentWidth, lineHeight);
            cursorY += lineHeight * 0.45;
            if (cursorY > TEX_HEIGHT - 70) {
                break;
            }
        }

        // Page number footer
        gc.setFill(mutedInk);
        gc.setFont(Font.font("Georgia", FontWeight.BOLD, 14));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("— " + pageNumber + " —", TEX_WIDTH / 2.0, TEX_HEIGHT - 36);

        WritableImage snapshot = new WritableImage(TEX_WIDTH, TEX_HEIGHT);
        if (Platform.isFxApplicationThread()) {
            canvas.snapshot(null, snapshot);
            return snapshot;
        }
        CompletableFuture<Image> future = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                canvas.snapshot(null, snapshot);
                future.complete(snapshot);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        try {
            return future.get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            return snapshot;
        }
    }

    private double drawWrappedParagraph(
            GraphicsContext gc,
            String text,
            double x,
            double startY,
            double maxWidth,
            double lineHeight
    ) {
        if (text.isEmpty()) {
            return startY;
        }
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        double y = startY;
        double approxCharWidth = gc.getFont().getSize() * 0.50;
        int maxChars = Math.max(24, (int) (maxWidth / approxCharWidth));

        for (String word : words) {
            if (line.length() + word.length() + 1 > maxChars && !line.isEmpty()) {
                gc.fillText(line.toString(), x, y);
                y += lineHeight;
                line.setLength(0);
                if (y > TEX_HEIGHT - 70) {
                    return y;
                }
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty() && y <= TEX_HEIGHT - 70) {
            gc.fillText(line.toString(), x, y);
            y += lineHeight;
        }
        return y;
    }
}
