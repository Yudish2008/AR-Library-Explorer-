package com.arlibrary.book3d;

import com.arlibrary.books.Book;
import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.scene.CameraController;
import com.arlibrary.scene.LibraryScene;
import com.arlibrary.utils.Configuration;
import javafx.application.Platform;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 7 tests verifying 3D hardcover book geometry (covers, spine, layered pages),
 * smooth opening animation from 0° to -180°, and automatic BOOK_FOCUS camera positioning.
 */
class Stage7BookModelTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void hardcoverBookOpensSmoothlyFromClosedToSpread() {
        Book sample = new Book(
                "BK-TEST", "Test Volume", "A. Author", "Physics",
                "Test description", "Clothbound", 20,
                Color.rgb(120, 42, 42), 0, 9.0, 30.0, 25.0
        );
        Book3DModel model = new Book3DModel(sample);

        assertEquals(0.0, model.getOpenProgress(), 0.001);
        assertEquals(0.0, model.getFrontCover().getHingeAngle(), 0.01);
        assertFalse(model.getLeftPage().getRootGroup().isVisible());

        model.setTargetOpenProgress(1.0);
        for (int i = 0; i < 60; i++) {
            model.update(0.02);
        }

        assertTrue(model.isFullyOpen());
        assertEquals(-180.0, model.getFrontCover().getHingeAngle(), 0.5);
        assertTrue(model.getLeftPage().getRootGroup().isVisible());
        assertTrue(model.getRightPage().getRootGroup().isVisible());
    }

    @Test
    void sittingWithBookOpensHardcoverAndFocusesCamera(@TempDir Path tempDir) throws Exception {
        DatabaseConnection db = new DatabaseConnection(tempDir.resolve("stage7.db"));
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

            Book3DModel openModel = scene.getActiveOpenBookModel();
            assertNotNull(openModel, "3D hardcover book model must spawn when seated with a book");
            assertTrue(openModel.isFullyOpen(), "Book must finish opening");
            assertEquals(CameraController.Mode.BOOK_FOCUS, scene.getCameraController().getMode());
        } finally {
            scene.shutdown();
        }
    }
}
