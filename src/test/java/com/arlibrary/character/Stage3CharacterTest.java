package com.arlibrary.character;

import com.arlibrary.scene.LibraryEnvironment;
import com.arlibrary.scene.LightingManager;
import com.arlibrary.utils.AssetManager;
import com.arlibrary.utils.CollisionDetector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 3 tests for boy character geometry, entrance walk sequence,
 * WASD movement, and furniture/wall collision sliding.
 */
class Stage3CharacterTest {

    @Test
    void boyEntersLibraryAndTransitionsToIdle() {
        AssetManager assets = new AssetManager();
        LibraryEnvironment env = new LibraryEnvironment(assets, new LightingManager(assets));
        CollisionDetector detector = new CollisionDetector(
                -LibraryEnvironment.HALF_WIDTH + 24,
                LibraryEnvironment.HALF_WIDTH - 24,
                -LibraryEnvironment.HALF_DEPTH + 24,
                LibraryEnvironment.HALF_DEPTH - 24,
                env.getObstacles()
        );
        BoyCharacter boy = new BoyCharacter();
        CharacterController controller = new CharacterController(boy, detector);

        assertEquals(CharacterState.ENTERING, controller.getState());
        for (int i = 0; i < 120; i++) {
            controller.update(0.02, 0.0);
        }

        assertEquals(CharacterState.IDLE, controller.getState());
        assertTrue(boy.getZ() > -650.0, "Boy should walk inside the library entrance");
    }

    @Test
    void boyWalksWithWasdAndCollidesSmoothlyWithTablesAndWalls() {
        AssetManager assets = new AssetManager();
        LibraryEnvironment env = new LibraryEnvironment(assets, new LightingManager(assets));
        CollisionDetector detector = new CollisionDetector(
                -LibraryEnvironment.HALF_WIDTH + 24,
                LibraryEnvironment.HALF_WIDTH - 24,
                -LibraryEnvironment.HALF_DEPTH + 24,
                LibraryEnvironment.HALF_DEPTH - 24,
                env.getObstacles()
        );
        BoyCharacter boy = new BoyCharacter();
        CharacterController controller = new CharacterController(boy, detector);

        // Complete entrance sequence
        for (int i = 0; i < 120; i++) {
            controller.update(0.02, 0.0);
        }

        // Walk forward toward Table-1 at (0, -80)
        controller.setMovementInputs(true, false, false, false);
        for (int i = 0; i < 200; i++) {
            controller.update(0.02, 0.0);
        }

        // Must stop outside Table-1 (minZ = -140, radius = 24 -> Z <= -164)
        assertFalse(detector.isBlocked(boy.getX(), boy.getZ(), BoyCharacter.COLLISION_RADIUS));
        assertTrue(boy.getZ() <= -163.0, "Boy must not penetrate Table-1 obstacle");
    }
}
