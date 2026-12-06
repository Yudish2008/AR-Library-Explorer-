package com.arlibrary.character;

import com.arlibrary.books.Book;
import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.scene.LibraryEnvironment;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 6 tests verifying pulling out a chair at a reading table, sitting down,
 * auto-placing a carried book onto the table in reading pose, and standing back up.
 */
class Stage6SittingTableTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void boyPullsOutChairSitsPlacesBookReadsAndStandsUp(@TempDir Path tempDir) throws Exception {
        DatabaseConnection db = new DatabaseConnection(tempDir.resolve("stage6.db"));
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
            Book carried = scene.getBookManager().getCarriedBook();
            assertNotNull(carried);

            scene.getBoyCharacter().setPosition(-185, 0, -80);
            String sitMsg = scene.handleInteract();
            assertTrue(sitMsg.contains("Table-1"), "Expected sitting prompt for Table-1, got: " + sitMsg);
            assertEquals(LibraryScene.SitTransitionPhase.PULLING_CHAIR, scene.getSitPhase());

            LibraryEnvironment.ChairSlot chair = scene.getActiveChairSlot();
            assertNotNull(chair);

            for (int i = 0; i < 12; i++) {
                scene.update(0.02);
            }
            assertNotEquals(chair.restX(), chair.chairGroup().getTranslateX(), 1.0,
                    "Chair must pull outward away from table");

            for (int i = 0; i < 45; i++) {
                scene.update(0.02);
            }

            assertEquals(LibraryScene.SitTransitionPhase.SEATED, scene.getSitPhase());
            assertEquals(CharacterState.READING, scene.getCharacterController().getState());
            assertNull(scene.getBookManager().getCarriedBook());
            assertSame(carried, scene.getBookManager().getTableBook());

            scene.handleInteract();
            assertEquals(LibraryScene.SitTransitionPhase.STANDING_UP, scene.getSitPhase());

            for (int i = 0; i < 30; i++) {
                scene.update(0.02);
            }
            assertEquals(LibraryScene.SitTransitionPhase.NONE, scene.getSitPhase());
            assertEquals(CharacterState.IDLE, scene.getCharacterController().getState());
            assertEquals(chair.restX(), chair.chairGroup().getTranslateX(), 0.01);
        } finally {
            scene.shutdown();
        }
    }
}
