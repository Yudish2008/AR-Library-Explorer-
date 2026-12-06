package com.arlibrary.reading;

import com.arlibrary.books.Book;
import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.scene.LibraryScene;
import com.arlibrary.utils.Configuration;
import javafx.application.Platform;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 10 tests verifying chapter navigation, bookmark toggling,
 * reading timer &amp; progress calculation, font/day-night settings,
 * and local text document parsing via Java File I/O.
 */
class Stage10ReadingSystemTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void chaptersBookmarksTimerAndLocalFileParsingWork(@TempDir Path tempDir) throws Exception {
        PageContentRenderer renderer = new PageContentRenderer();
        Book book = new Book(
                "BK-READ", "Celestial Cartography", "A. Pendelton", "Astronomy",
                "Star maps and celestial navigation.", "Leatherbound", 20,
                Color.rgb(38, 72, 114), 1, 8.0, 29.0, 24.0
        );

        List<PageContentRenderer.ChapterInfo> chapters = renderer.getChapters(book);
        assertTrue(chapters.size() >= 3);
        assertEquals(1, chapters.get(0).startPage());

        Path tempTxt = tempDir.resolve("sample_book.txt");
        Files.writeString(tempTxt, "First page content from local Java file reader. ".repeat(12));
        assertTrue(renderer.loadLocalBookFile(book.getId(), tempTxt));
        PageContentRenderer.PageContent p1 = renderer.buildPageContent(book, 1);
        assertTrue(p1.bodyText().contains("local Java file reader"));

        DatabaseConnection db = new DatabaseConnection(tempDir.resolve("stage10.db"));
        CompletableFuture<LibraryScene> future = new CompletableFuture<>();
        Platform.runLater(() -> future.complete(new LibraryScene(new Configuration(), db)));
        LibraryScene scene = future.get(10, TimeUnit.SECONDS);

        try {
            for (int i = 0; i < 120; i++) {
                scene.update(0.02);
            }
            scene.getBoyCharacter().setPosition(-490, 0, 0);
            scene.handlePickupOrPlaceBook();
            for (int i = 0; i < 25; i++) {
                scene.update(0.02);
            }
            scene.getBoyCharacter().setPosition(-185, 0, -80);
            scene.handleInteract();
            for (int i = 0; i < 95; i++) {
                scene.update(0.02);
            }

            ReadingController rc = scene.getReadingController();
            assertTrue(rc.isReadingActive());
            assertEquals(0, rc.getCurrentLeftPage());

            List<PageContentRenderer.ChapterInfo> activeChapters = rc.getActiveChapters();
            rc.jumpToChapter(activeChapters.get(1));
            assertTrue(rc.getCurrentLeftPage() >= 4);

            assertTrue(rc.toggleCurrentBookmark());
            assertTrue(rc.isCurrentSpreadBookmarked());
            assertEquals(1, rc.getActiveBookmarks().size());

            rc.tick(65.0, true);
            assertFalse(rc.getFormattedReadingTime().equals("00:00"));

            rc.setFontScale(1.18);
            assertEquals(1.18, rc.getContentRenderer().getFontScale(), 0.01);
            rc.setNightMode(true);
            assertTrue(rc.getContentRenderer().isNightMode());
        } finally {
            scene.shutdown();
        }
    }
}
