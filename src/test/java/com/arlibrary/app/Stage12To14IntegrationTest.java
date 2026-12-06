package com.arlibrary.app;

import com.arlibrary.books.Book;
import com.arlibrary.character.CharacterState;
import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.database.ReadingProgressDAO;
import com.arlibrary.pageengine.ReadingGestureHandler;
import com.arlibrary.reading.PageContentRenderer;
import com.arlibrary.scene.CameraController;
import com.arlibrary.scene.LibraryScene;
import com.arlibrary.ui.MainMenu;
import com.arlibrary.utils.Configuration;
import javafx.application.Platform;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stages 12-14 end-to-end acceptance tests verifying the complete 14-step
 * library exploration &amp; reading workflow, MainMenu SQLite resume,
 * bounded LRU page-texture caching, and low-graphics mode optimization.
 */
class Stage12To14IntegrationTest {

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
    void pageTextureLruCacheStaysBoundedDuringLongReadingSessions() {
        PageContentRenderer renderer = new PageContentRenderer();
        Book book = new Book(
                "BK-CACHE", "Cache Stress Volume", "Prof. Mercer", "Mathematics",
                "Testing bounded LRU page caching.", "Linen", 50,
                Color.rgb(58, 92, 98), 6, 9.0, 29.0, 24.0
        );

        for (int p = 1; p <= 40; p++) {
            renderer.renderPage(book, p, (p % 2 == 0), false);
        }

        assertTrue(renderer.getCachedPageCount() <= PageContentRenderer.MAX_CACHED_PAGES,
                "LRU texture cache must stay bounded at <= " + PageContentRenderer.MAX_CACHED_PAGES);
    }

    @Test
    void fullEndToEndExperienceAndMainMenuResumeWorkAcrossRestarts() throws Exception {
        Path tempDir = Files.createTempDirectory("arlib_e2e_");
        Path dbFile = tempDir.resolve("e2e_library.db");
        String readBookId;

        try (DatabaseConnection db1 = new DatabaseConnection(dbFile)) {
            CompletableFuture<LibraryScene> f1 = new CompletableFuture<>();
            Platform.runLater(() -> f1.complete(new LibraryScene(new Configuration(), db1)));
            LibraryScene scene = f1.get(10, TimeUnit.SECONDS);

            // 1. Boy enters library
            assertEquals(CharacterState.ENTERING, scene.getCharacterController().getState());
            for (int i = 0; i < 120; i++) {
                scene.update(0.02);
            }
            assertEquals(CharacterState.IDLE, scene.getCharacterController().getState());

            // 2-5. Boy walks to bookshelf, selects & picks up a book
            scene.getBoyCharacter().setPosition(-490, 0, 0);
            scene.handleInteract();
            assertNotNull(scene.getBookManager().getSelectedBook());
            scene.handlePickupOrPlaceBook();
            for (int i = 0; i < 25; i++) {
                scene.update(0.02);
            }
            assertEquals(CharacterState.CARRYING, scene.getCharacterController().getState());
            readBookId = scene.getBookManager().getCarriedBook().getId();

            // 6-10. Walks to reading table, pulls chair, sits, places & opens book, camera focuses
            scene.getBoyCharacter().setPosition(-185, 0, -80);
            scene.handleInteract();
            for (int i = 0; i < 95; i++) {
                scene.update(0.02);
            }
            assertEquals(CharacterState.READING, scene.getCharacterController().getState());
            assertEquals(CameraController.Mode.BOOK_FOCUS, scene.getCameraController().getMode());
            assertTrue(scene.getActiveOpenBookModel().isFullyOpen());

            // 11-14. Grabs corner, curls & swipes forward, bookmarks, turns reverse, toggles low-graphics
            ReadingGestureHandler gestures = scene.getReadingGestureHandler();
            assertTrue(gestures.startInteractiveGrab(true, 1.0, 990, 210));
            for (int step = 1; step <= 14; step++) {
                gestures.updateInteractiveDrag(990 - step * 35.0, 210 + step * 5.0);
                scene.update(0.02);
            }
            gestures.endInteractiveGrab();
            for (int i = 0; i < 110; i++) {
                scene.update(0.02);
            }
            assertEquals(2, scene.getReadingController().getCurrentLeftPage());
            assertTrue(scene.getReadingController().toggleCurrentBookmark());

            scene.toggleLowGraphicsMode();
            assertTrue(scene.getConfiguration().isLowGraphicsMode());

            scene.shutdown();
        }

        // Restart session -> MainMenu offers Resume Last Book -> resumes directly at page 2
        try (DatabaseConnection db2 = new DatabaseConnection(dbFile)) {
            CompletableFuture<LibraryScene> f2 = new CompletableFuture<>();
            Platform.runLater(() -> f2.complete(new LibraryScene(new Configuration(), db2)));
            LibraryScene scene2 = f2.get(10, TimeUnit.SECONDS);

            Optional<ReadingProgressDAO.SavedProgress> recent = scene2.findMostRecentSavedProgress();
            assertTrue(recent.isPresent());
            assertEquals(readBookId, recent.get().bookId());
            assertEquals(2, recent.get().currentPage());

            CompletableFuture<MainMenu> menuFuture = new CompletableFuture<>();
            Platform.runLater(() -> {
                MainMenu menu = new MainMenu();
                menu.setResumeTarget(scene2.findBookById(recent.get().bookId()), recent.get());
                menuFuture.complete(menu);
            });
            MainMenu menu = menuFuture.get(10, TimeUnit.SECONDS);
            assertTrue(menu.isShowing());

            assertTrue(scene2.resumeBookById(recent.get().bookId()));
            assertEquals(CharacterState.READING, scene2.getCharacterController().getState());
            assertEquals(CameraController.Mode.BOOK_FOCUS, scene2.getCameraController().getMode());
            assertEquals(2, scene2.getReadingController().getCurrentLeftPage());
            assertTrue(scene2.getReadingController().isCurrentSpreadBookmarked());

            menu.hide();
            assertFalse(menu.isShowing());
            scene2.shutdown();
        } finally {
            Files.deleteIfExists(dbFile);
            Files.deleteIfExists(tempDir);
        }
    }
}
