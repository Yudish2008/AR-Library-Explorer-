package com.arlibrary.scene;

import com.arlibrary.utils.AssetManager;
import com.arlibrary.utils.Configuration;
import com.arlibrary.database.DatabaseConnection;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 2 tests for procedural textures/materials reuse, library room geometry,
 * bookshelves &amp; individual books, lighting presets, and camera controller transforms.
 */
class Stage2EnvironmentTest {

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void assetManagerReusesCachedMaterialsAndTextures() {
        AssetManager assets = new AssetManager();
        var oak1 = assets.getOakWoodMaterial();
        var oak2 = assets.getOakWoodMaterial();
        assertSame(oak1, oak2, "Shared oak material must be cached and reused");

        var spineA = assets.getBookSpineMaterial(0);
        var spineB = assets.getBookSpineMaterial(10);
        assertSame(spineA, spineB, "Book palette index should wrap and reuse material");
        assertTrue(assets.getCachedTextureCount() >= 1);
    }

    @Test
    void libraryEnvironmentBuildsBookshelvesHundredsOfBooksAndFurniture() {
        AssetManager assets = new AssetManager();
        LightingManager lighting = new LightingManager(assets);
        LibraryEnvironment env = new LibraryEnvironment(assets, lighting);

        assertEquals(9, env.getBookshelfCount());
        assertTrue(env.getBookCount() >= 450,
                "Expected hundreds of individual 3D books, found " + env.getBookCount());
        assertEquals(2, env.getReadingTableGroups().size());
        assertEquals(4, env.getChairGroups().size());
        assertTrue(env.getObstacles().size() >= 15);
    }

    @Test
    void lightingManagerHandlesDayNightAndLowGraphicsModes() {
        AssetManager assets = new AssetManager();
        LightingManager lighting = new LightingManager(assets);
        new LibraryEnvironment(assets, lighting);

        int dayLights = lighting.getActivePointLightCount();
        assertEquals(12, dayLights);

        lighting.setNightMode(true);
        assertTrue(lighting.isNightMode());
        assertEquals(6, lighting.getActivePointLightCount(),
                "Window sunlights should turn off in night mode");

        lighting.setLowGraphicsMode(true);
        assertTrue(lighting.getActivePointLightCount() < 6,
                "Low-graphics mode should reduce active point lights");
    }

    @Test
    void cameraControllerClampsBoundsAndUpdatesPose() {
        CameraController cam = new CameraController();
        cam.setRoomBounds(-500, 500, -350, -40, -600, 600);
        cam.snapToPose(9999, 50, -9999, 45, 80);

        assertEquals(500.0, cam.getX(), 0.001);
        assertEquals(-40.0, cam.getY(), 0.001);
        assertEquals(-600.0, cam.getZ(), 0.001);
        assertFalse(Double.isNaN(cam.getYawDegrees()));
    }

    @Test
    void librarySceneInitializesSubScene(@TempDir Path tempDir) throws Exception {
        DatabaseConnection db = new DatabaseConnection(tempDir.resolve("stage2.db"));
        CompletableFuture<LibraryScene> future = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                future.complete(new LibraryScene(new Configuration(), db));
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        LibraryScene scene = future.get(10, TimeUnit.SECONDS);
        try {
            assertTrue(scene.getEnvironment().getBookCount() > 400);
            assertEquals(scene.getCameraController().getCamera(), scene.getSubScene().getCamera());
        } finally {
            scene.shutdown();
        }
    }
}
