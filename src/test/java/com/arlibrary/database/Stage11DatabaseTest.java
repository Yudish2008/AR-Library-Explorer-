package com.arlibrary.database;

import com.arlibrary.books.Book;
import com.arlibrary.reading.BookmarkManager;
import com.arlibrary.scene.LibraryScene;
import com.arlibrary.utils.Configuration;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 11 tests verifying SQLite JDBC schema creation, batch book catalog seeding,
 * background progress &amp; bookmark persistence, reading history logging,
 * and resuming reading at the exact saved page after restarting LibraryScene.
 */
class Stage11DatabaseTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
            // Toolkit already started
        }
    }

    @Test
    void sqlitePersistsCatalogProgressBookmarksHistoryAndResumesAcrossRestarts() throws Exception {
        Path tempDir = Files.createTempDirectory("arlib_db_test_");
        Path dbFile = tempDir.resolve("test_library.db");

        String targetBookId;

        // Session 1: Open book, jump to page 6, add bookmark, tick timer, close & shut down
        try (DatabaseConnection db1 = new DatabaseConnection(dbFile)) {
            CompletableFuture<LibraryScene> f1 = new CompletableFuture<>();
            Platform.runLater(() -> f1.complete(new LibraryScene(new Configuration(), db1)));
            LibraryScene scene1 = f1.get(10, TimeUnit.SECONDS);

            db1.flushAndAwait(3000);
            assertTrue(scene1.getBookDAO().countBooks() >= 450);
            assertTrue(scene1.getBookDAO().listCategories().size() >= 4);
            assertTrue(scene1.getBookDAO().listAuthors().size() >= 4);

            for (int i = 0; i < 120; i++) {
                scene1.update(0.02);
            }
            scene1.getBoyCharacter().setPosition(-490, 0, 0);
            scene1.handlePickupOrPlaceBook();
            for (int i = 0; i < 25; i++) {
                scene1.update(0.02);
            }
            scene1.getBoyCharacter().setPosition(-185, 0, -80);
            scene1.handleInteract();
            for (int i = 0; i < 95; i++) {
                scene1.update(0.02);
            }

            Book opened = scene1.getReadingController().getActiveBook();
            targetBookId = opened.getId();

            scene1.getReadingController().jumpToPage(6);
            assertEquals(6, scene1.getReadingController().getCurrentLeftPage());
            assertTrue(scene1.getReadingController().toggleCurrentBookmark());
            scene1.getReadingController().tick(42.0, true);

            scene1.shutdown();
        }

        // Session 2: Fresh DatabaseConnection & LibraryScene -> verify resume from SQLite
        try (DatabaseConnection db2 = new DatabaseConnection(dbFile)) {
            CompletableFuture<LibraryScene> f2 = new CompletableFuture<>();
            Platform.runLater(() -> f2.complete(new LibraryScene(new Configuration(), db2)));
            LibraryScene scene2 = f2.get(10, TimeUnit.SECONDS);

            Optional<ReadingProgressDAO.SavedProgress> recent = scene2.findMostRecentSavedProgress();
            assertTrue(recent.isPresent());
            assertEquals(targetBookId, recent.get().bookId());
            assertEquals(6, recent.get().currentPage());
            assertTrue(recent.get().readingSeconds() >= 40.0);

            List<ReadingProgressDAO.HistoryEntry> history = scene2.getReadingProgressDAO().listRecentHistory(5);
            assertEquals(1, history.size());
            assertEquals(targetBookId, history.get(0).bookId());

            List<BookmarkManager.BookmarkEntry> savedBookmarks = scene2.getBookmarkDAO().findByBookId(targetBookId);
            assertEquals(1, savedBookmarks.size());
            assertEquals(7, savedBookmarks.get(0).pageNumber());

            // Open the exact same book again -> ReadingController must automatically resume at page 6
            Book sameBook = scene2.getBookManager().getAllBooks().stream()
                    .filter(b -> b.getId().equals(targetBookId))
                    .findFirst()
                    .orElseThrow();

            scene2.getBookInteraction().attachBookToCarryAnchor(sameBook, scene2.getBoyCharacter().getCarryAnchor());
            scene2.getCharacterController().setCarryingBook(true);
            for (int i = 0; i < 120; i++) {
                scene2.update(0.02);
            }
            scene2.getBoyCharacter().setPosition(-185, 0, -80);
            scene2.handleInteract();
            for (int i = 0; i < 95; i++) {
                scene2.update(0.02);
            }

            assertEquals(6, scene2.getReadingController().getCurrentLeftPage(),
                    "ReadingController must resume at saved page 6 after restart");
            assertTrue(scene2.getReadingController().isCurrentSpreadBookmarked(),
                    "Saved bookmark from previous session must be restored");
            scene2.shutdown();
        } finally {
            Files.deleteIfExists(dbFile);
            Files.deleteIfExists(tempDir);
        }
    }
}
