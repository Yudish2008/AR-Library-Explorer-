package com.arlibrary.pageengine;

import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.scene.LibraryScene;
import com.arlibrary.utils.Configuration;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 9 integration tests verifying interactive corner grabbing, drag-curling,
 * early release snap-back, committed forward swipe, and reverse page swipe.
 */
class Stage9PageSwipeTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void interactiveCornerGrabDragAndReverseSwipeUpdateBookSpread(@TempDir Path tempDir) throws Exception {
        DatabaseConnection db = new DatabaseConnection(tempDir.resolve("stage9.db"));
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

            assertEquals(0, scene.getCurrentLeftSpreadPage());
            ReadingGestureHandler gestures = scene.getReadingGestureHandler();

            assertTrue(gestures.startInteractiveGrab(true, 1.0, 980, 220));
            assertTrue(gestures.isGestureActive());
            gestures.updateInteractiveDrag(920, 230);
            for (int i = 0; i < 6; i++) {
                scene.update(0.02);
            }
            gestures.endInteractiveGrab();
            assertFalse(gestures.isGestureActive());
            for (int i = 0; i < 80; i++) {
                scene.update(0.02);
            }
            assertEquals(0, scene.getCurrentLeftSpreadPage(), "Short drag should cancel back to resting spread");

            assertTrue(gestures.startInteractiveGrab(true, 1.0, 1000, 210));
            for (int step = 1; step <= 14; step++) {
                gestures.updateInteractiveDrag(1000 - step * 35.0, 210 + step * 6.0);
                scene.update(0.02);
            }
            gestures.endInteractiveGrab();
            for (int i = 0; i < 110; i++) {
                scene.update(0.02);
            }
            assertEquals(2, scene.getCurrentLeftSpreadPage(), "Completed swipe must advance to pages 2-3");

            assertTrue(gestures.startInteractiveGrab(false, -1.0, 300, 620));
            for (int step = 1; step <= 14; step++) {
                gestures.updateInteractiveDrag(300 + step * 35.0, 620 - step * 5.0);
                scene.update(0.02);
            }
            gestures.endInteractiveGrab();
            for (int i = 0; i < 110; i++) {
                scene.update(0.02);
            }
            assertEquals(0, scene.getCurrentLeftSpreadPage(), "Reverse swipe must return to pages 0-1");
        } finally {
            scene.shutdown();
        }
    }
}
