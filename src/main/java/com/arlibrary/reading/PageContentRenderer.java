package com.arlibrary.reading;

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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Renders readable book pages (chapters, headings, multi-paragraph prose,
 * procedural plate illustrations, margins, page numbers, and bookmark ribbons)
 * onto cached JavaFX {@link Image} textures for the 3D book and turning sheet.
 */
public final class PageContentRenderer {

    public record ChapterInfo(int chapterNumber, String title, int startPage) {
        @Override
        public String toString() {
            return "Ch. " + chapterNumber + ": " + title + " (p. " + startPage + ")";
        }
    }

    public record PageContent(
            int pageNumber,
            String chapterHeading,
            String bodyText,
            boolean hasIllustration
    ) {
    }

    private static final int TEX_WIDTH = 512;
    private static final int TEX_HEIGHT = 720;
    public static final int MAX_CACHED_PAGES = 24;

    private final Map<String, Image> textureCache = new LinkedHashMap<>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Image> eldest) {
            return size() > MAX_CACHED_PAGES;
        }
    };
    private final Map<String, List<String>> localBookParagraphsCache = new HashMap<>();

    public int getCachedPageCount() {
        return textureCache.size();
    }

    private boolean nightMode = false;
    private double fontScale = 1.0;

    public boolean isNightMode() {
        return nightMode;
    }

    public void setNightMode(boolean nightMode) {
        if (this.nightMode != nightMode) {
            this.nightMode = nightMode;
            textureCache.clear();
        }
    }

    public double getFontScale() {
        return fontScale;
    }

    public void setFontScale(double fontScale) {
        double clamped = Math.max(0.85, Math.min(1.30, fontScale));
        if (Math.abs(this.fontScale - clamped) > 0.01) {
            this.fontScale = clamped;
            textureCache.clear();
        }
    }

    public void clearCache() {
        textureCache.clear();
    }

    /**
     * Loads optional plain-text paragraphs from a local UTF-8 file using Java File I/O.
     */
    public boolean loadLocalBookFile(String bookId, Path textFile) {
        if (bookId == null || textFile == null || !Files.isRegularFile(textFile)) {
            return false;
        }
        try {
            String raw = Files.readString(textFile, StandardCharsets.UTF_8);
            List<String> chunks = splitIntoPageChunks(raw, 420);
            if (!chunks.isEmpty()) {
                localBookParagraphsCache.put(bookId, chunks);
                textureCache.clear();
                return true;
            }
        } catch (IOException ignored) {
            return false;
        }
        return false;
    }

    public List<ChapterInfo> getChapters(Book book) {
        int totalPages = (book != null) ? Math.max(4, book.getPageCount()) : 12;
        String category = (book != null) ? book.getCategory() : "Literature";
        String[] chapterNames = getChapterTitlesForCategory(category);

        List<ChapterInfo> chapters = new ArrayList<>();
        int step = Math.max(4, totalPages / chapterNames.length);
        int chapterNum = 1;
        for (int p = 1; p <= totalPages && chapterNum <= chapterNames.length; p += step) {
            chapters.add(new ChapterInfo(chapterNum, chapterNames[chapterNum - 1], p));
            chapterNum++;
        }
        return chapters;
    }

    public PageContent buildPageContent(Book book, int pageNumber) {
        if (book == null) {
            return new PageContent(pageNumber, null, "No book selected.", false);
        }
        if (pageNumber <= 0) {
            String titleBody = book.getDescription()
                    + "\n\nAuthor: " + book.getAuthor()
                    + "\nCategory: " + book.getCategory()
                    + "\nEdition: " + book.getCoverDesign()
                    + "\nTotal Pages: " + book.getPageCount()
                    + "\n\nSwipe or drag any page corner in 3D to begin reading.";
            return new PageContent(0, book.getTitle(), titleBody, true);
        }
        if (pageNumber > book.getPageCount()) {
            return new PageContent(
                    book.getPageCount(),
                    "End of Volume",
                    "You have reached the final leaf of \"" + book.getTitle() + "\" by " + book.getAuthor() + ".",
                    false
            );
        }

        List<String> localChunks = localBookParagraphsCache.get(book.getId());
        if (localChunks != null && pageNumber - 1 < localChunks.size()) {
            String heading = (pageNumber == 1) ? "Chapter 1" : null;
            return new PageContent(pageNumber, heading, localChunks.get(pageNumber - 1), false);
        }

        List<ChapterInfo> chapters = getChapters(book);
        String heading = null;
        ChapterInfo activeChapter = chapters.get(0);
        for (ChapterInfo ch : chapters) {
            if (ch.startPage() == pageNumber) {
                heading = "Chapter " + ch.chapterNumber() + " — " + ch.title();
            }
            if (ch.startPage() <= pageNumber) {
                activeChapter = ch;
            }
        }

        boolean illustration = (pageNumber % 4 == 2);
        String body = generateRichProse(book, activeChapter, pageNumber);
        return new PageContent(pageNumber, heading, body, illustration);
    }

    public Image renderPage(Book book, int pageNumber, boolean leftSide, boolean bookmarked) {
        String bookId = (book != null) ? book.getId() : "DEFAULT";
        String key = bookId + "#" + pageNumber + "#" + leftSide + "#" + nightMode + "#"
                + String.format("%.2f", fontScale) + "#" + bookmarked;
        return textureCache.computeIfAbsent(key, k -> renderPageInternal(book, pageNumber, leftSide, bookmarked));
    }

    private Image renderPageInternal(Book book, int pageNumber, boolean leftSide, boolean bookmarked) {
        PageContent content = buildPageContent(book, pageNumber);
        Canvas canvas = new Canvas(TEX_WIDTH, TEX_HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Color paper = nightMode ? Color.rgb(32, 36, 46) : Color.rgb(250, 245, 232);
        Color gutter = nightMode ? Color.rgb(20, 23, 31) : Color.rgb(220, 211, 190);
        Color ink = nightMode ? Color.rgb(228, 224, 212) : Color.rgb(42, 38, 34);
        Color mutedInk = nightMode ? Color.rgb(160, 166, 178) : Color.rgb(112, 102, 90);
        Color accent = nightMode ? Color.rgb(224, 184, 104) : Color.rgb(134, 52, 42);

        gc.setFill(paper);
        gc.fillRect(0, 0, TEX_WIDTH, TEX_HEIGHT);

        for (int i = 0; i < 28; i++) {
            double t = i / 28.0;
            gc.setFill(gutter.interpolate(paper, t));
            double x = leftSide ? (TEX_WIDTH - i - 1) : i;
            gc.fillRect(x, 0, 1.5, TEX_HEIGHT);
        }

        gc.setStroke(mutedInk.deriveColor(0, 1, 1, 0.28));
        gc.setLineWidth(1.0);
        gc.strokeRect(24, 24, TEX_WIDTH - 48, TEX_HEIGHT - 48);

        if (bookmarked && pageNumber > 0) {
            double rx = leftSide ? 44 : (TEX_WIDTH - 66);
            gc.setFill(Color.rgb(198, 52, 48));
            gc.fillPolygon(
                    new double[]{rx, rx + 22, rx + 22, rx + 11, rx},
                    new double[]{24, 24, 72, 58, 72},
                    5
            );
        }

        double marginLeft = leftSide ? 42 : 48;
        double contentWidth = TEX_WIDTH - 90;

        String header = (book != null) ? book.getTitle() : "AR Library Reader";
        gc.setFill(mutedInk);
        gc.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        gc.setTextAlign(leftSide ? TextAlignment.LEFT : TextAlignment.RIGHT);
        gc.fillText(header, leftSide ? marginLeft : (TEX_WIDTH - 42), 50);

        double cursorY = 90;
        if (content.chapterHeading() != null && !content.chapterHeading().isBlank()) {
            gc.setFill(accent);
            gc.setFont(Font.font("Georgia", FontWeight.BOLD, 18 * fontScale));
            gc.setTextAlign(TextAlignment.LEFT);
            gc.fillText(content.chapterHeading(), marginLeft, cursorY);
            cursorY += 10;
            gc.setStroke(accent.deriveColor(0, 1, 1, 0.45));
            gc.strokeLine(marginLeft, cursorY, marginLeft + contentWidth * 0.65, cursorY);
            cursorY += 26;
        }

        if (content.hasIllustration() && pageNumber > 0) {
            drawProceduralPlate(gc, book, pageNumber, marginLeft, cursorY, contentWidth, 145, accent, mutedInk);
            cursorY += 165;
        }

        gc.setFill(ink);
        double fontSize = 14.2 * fontScale;
        gc.setFont(Font.font("Georgia", FontWeight.NORMAL, fontSize));
        gc.setTextAlign(TextAlignment.LEFT);
        double lineHeight = fontSize * 1.46;

        String[] paragraphs = content.bodyText().split("\n");
        for (String paragraph : paragraphs) {
            cursorY = drawWrappedParagraph(gc, paragraph.trim(), marginLeft, cursorY, contentWidth, lineHeight);
            cursorY += lineHeight * 0.42;
            if (cursorY > TEX_HEIGHT - 68) {
                break;
            }
        }

        gc.setFill(mutedInk);
        gc.setFont(Font.font("Georgia", FontWeight.BOLD, 14));
        gc.setTextAlign(TextAlignment.CENTER);
        String footerText = (pageNumber <= 0) ? "TITLE LEAF" : ("— " + pageNumber + " —");
        gc.fillText(footerText, TEX_WIDTH / 2.0, TEX_HEIGHT - 36);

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

    private void drawProceduralPlate(
            GraphicsContext gc,
            Book book,
            int pageNumber,
            double x,
            double y,
            double w,
            double h,
            Color accent,
            Color muted
    ) {
        gc.setStroke(muted.deriveColor(0, 1, 1, 0.55));
        gc.setLineWidth(1.2);
        gc.strokeRect(x, y, w, h);

        double cx = x + w / 2.0;
        double cy = y + h / 2.0 - 6;

        // Geometric library plate motif (astronomical/architectural diagram)
        gc.setStroke(accent.deriveColor(0, 1, 1, 0.78));
        gc.strokeOval(cx - 46, cy - 46, 92, 92);
        gc.strokeOval(cx - 28, cy - 28, 56, 56);
        gc.strokeLine(cx - 64, cy, cx + 64, cy);
        gc.strokeLine(cx, cy - 52, cx, cy + 52);

        double angle = pageNumber * 0.55;
        double px = cx + Math.cos(angle) * 46;
        double py = cy + Math.sin(angle) * 46;
        gc.setFill(accent);
        gc.fillOval(px - 4.5, py - 4.5, 9, 9);

        gc.setFill(muted);
        gc.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("Fig. " + pageNumber + " — Plate from " + book.getCategory(), cx, y + h - 10);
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
        int maxChars = Math.max(22, (int) (maxWidth / approxCharWidth));

        for (String word : words) {
            if (line.length() + word.length() + 1 > maxChars && !line.isEmpty()) {
                gc.fillText(line.toString(), x, y);
                y += lineHeight;
                line.setLength(0);
                if (y > TEX_HEIGHT - 68) {
                    return y;
                }
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty() && y <= TEX_HEIGHT - 68) {
            gc.fillText(line.toString(), x, y);
            y += lineHeight;
        }
        return y;
    }

    private static List<String> splitIntoPageChunks(String text, int maxChars) {
        List<String> chunks = new ArrayList<>();
        String normalized = text.replace("\r\n", "\n").trim();
        int idx = 0;
        while (idx < normalized.length()) {
            int end = Math.min(normalized.length(), idx + maxChars);
            if (end < normalized.length()) {
                int space = normalized.lastIndexOf(' ', end);
                if (space > idx + 80) {
                    end = space;
                }
            }
            chunks.add(normalized.substring(idx, end).trim());
            idx = end;
        }
        return chunks;
    }

    private static String[] getChapterTitlesForCategory(String category) {
        return switch (category) {
            case "Physics" -> new String[]{"Laws of Curvature", "Equilibrium & Tension", "Optics of Parchment"};
            case "Astronomy" -> new String[]{"Meridian Skies", "Planetary Orbits", "Star Catalogs"};
            case "Architecture" -> new String[]{"Timber & Stone", "Vaults of Quiet Light", "The Reading Hall"};
            case "Mathematics" -> new String[]{"Curves & Tangents", "Arc Length Proofs", "Harmonic Proportions"};
            default -> new String[]{"Opening Reflections", "In the Quiet Hall", "Collected Observations"};
        };
    }

    private static String generateRichProse(Book book, ChapterInfo chapter, int pageNumber) {
        return String.format(
                "In %s, %s examines the principles behind %s (Section %d). "
                        + "Walking beneath the tall oak beams of the reading hall, every volume preserves "
                        + "centuries of careful observation and craftsmanship.\n\n"
                        + "Notice how natural paper responds along the center binding: lifting one corner "
                        + "introduces gentle tension across the sheet, curving around the spine before settling "
                        + "softly onto the opposite side without crease or haste.\n\n"
                        + "Use bookmarks to mark key passages in \"%s\", adjust typography in Settings, "
                        + "or swipe backward at any time to revisit earlier plates.",
                chapter.title(),
                book.getAuthor(),
                book.getCategory().toLowerCase(),
                pageNumber,
                book.getTitle()
        );
    }
}
