package com.arlibrary.app;

import com.arlibrary.utils.Configuration;
import javafx.scene.PerspectiveCamera;
import javafx.scene.shape.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 1 verification tests for Java runtime compatibility, configuration defaults,
 * and JavaFX 3D class availability.
 */
class Stage1SetupTest {

    @Test
    void javaRuntimeMeetsMinimumRequirement() {
        assertTrue(Configuration.isJavaVersionSupported(),
                "Java 21+ is required");
        assertTrue(Configuration.getRuntimeJavaFeatureVersion() >= 21);
    }

    @Test
    void configurationDefaultsAreValid() {
        Configuration config = new Configuration();
        assertFalse(config.isLowGraphicsMode());
        assertTrue(config.isAntialiasingEnabled());

        config.setLowGraphicsMode(true);
        assertFalse(config.isAntialiasingEnabled(),
                "Low-graphics mode must disable antialiasing");
    }

    @Test
    void javafx3dClassesCanBeInstantiated() {
        PerspectiveCamera camera = new PerspectiveCamera(true);
        camera.setFieldOfView(Configuration.CAMERA_FIELD_OF_VIEW);
        Box box = new Box(10, 10, 10);

        assertNotNull(camera);
        assertEquals(Configuration.CAMERA_FIELD_OF_VIEW, camera.getFieldOfView(), 0.0001);
        assertEquals(10.0, box.getWidth(), 0.0001);
    }
}
