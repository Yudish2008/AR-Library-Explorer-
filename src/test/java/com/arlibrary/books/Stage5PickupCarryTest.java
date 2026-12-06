package com.arlibrary.books;

import com.arlibrary.character.CharacterState;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 5 tests verifying animated book pickup from shelf, carrying attachment
 * to the boy's hands, and placing the carried book onto a reading table.
 */
class Stage5PickupCarryTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void boyPicksUpBookCarriesItAndPlacesOnReadingTable(@TempDir Path tempDir) throws Exception {
        DatabaseConnection db = new DatabaseConnection(tempDir.resolve("stage5.db"));
        CompletableFuture<LibraryScene> future = new CompletableFuture<>();
        Platform.runLater(() -> future.complete(new LibraryScene(new Configuration(), db)));
        LibraryScene scene = future.get(10, TimeUnit.SECONDS);

        try {
            for (int i = 0; i < 120; i++) {
                scene.update(0.02);
            }
            assertEquals(CharacterState.IDLE, scene.getCharacterController().getState());

            scene.getBoyCharacter().setPosition(-490, 0, 0);
            String msg = scene.handlePickupOrPlaceBook();
            assertTrue(msg.contains("Picking up"), "Expected pickup message, got: " + msg);
            assertEquals(CharacterState.PICKING_UP, scene.getCharacterController().getState());

            for (int i = 0; i < 25; i++) {
                scene.update(0.02);
            }

            Book carried = scene.getBookManager().getCarriedBook();
            assertNotNull(carried, "Book should now be carried");
            assertTrue(carried.isPickedUp());
            assertFalse(carried.getShelfMesh().isVisible());
            assertEquals(CharacterState.CARRYING, scene.getCharacterController().getState());
            assertEquals(1, scene.getBoyCharacter().getCarryAnchor().getChildren().size(),
                    "Closed 3D book prop must be attached to boy's carry anchor");

            scene.getBoyCharacter().setPosition(-150, 0, -80);
            String placeMsg = scene.handlePickupOrPlaceBook();
            assertTrue(placeMsg.contains("Table-1"), "Expected placement on Table-1, got: " + placeMsg);
            assertNull(scene.getBookManager().getCarriedBook());
            assertSame(carried, scene.getBookManager().getTableBook());
            assertEquals(0, scene.getBoyCharacter().getCarryAnchor().getChildren().size());
            assertEquals(CharacterState.IDLE, scene.getCharacterController().getState());
            assertNotNull(scene.getActiveTableStation());
            assertEquals(1, scene.getActiveTableStation().tableBookAnchor().getChildren().size());
        } finally {
            scene.shutdown();
        }
    }
}
