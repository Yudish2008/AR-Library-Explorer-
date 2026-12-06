package com.arlibrary.pageengine;

import com.arlibrary.books.Book;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 8 tests verifying the independent Java 3D page-curl engine:
 * subdivided mesh topology, spine constraints &amp; inextensible arc length,
 * corner curl deformation, physics settling, non-overlapping state machine,
 * forward &amp; reverse turns, and JavaFX texture rendering.
 */
class Stage8PageEngineTest {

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
    void pageDeformerPreservesSpineAnchorAndArcLengthWithoutStretching() {
        PageMesh mesh = new PageMesh(18.0, 24.0);
        PageDeformer deformer = new PageDeformer();

        deformer.deform(mesh, 0.48, 0.85, 0.7, 1.15, 0.0);

        float[] front = mesh.getFrontPointsBuffer();
        float[] back = mesh.getBackPointsBuffer();
        int cols = mesh.getCols();
        int rows = mesh.getRows();
        int stride = cols + 1;

        for (int r = 0; r <= rows; r++) {
            int spineIdx = (r * stride) * 3;
            assertEquals(0.0f, front[spineIdx], 0.001f, "Spine X must stay anchored at 0");
            assertEquals(0.0f, front[spineIdx + 1], 0.5f, "Spine Y must stay anchored near 0");

            double arcLength = 0.0;
            for (int c = 1; c <= cols; c++) {
                int i0 = (r * stride + (c - 1)) * 3;
                int i1 = (r * stride + c) * 3;
                double dx = front[i1] - front[i0];
                double dy = front[i1 + 1] - front[i0 + 1];
                arcLength += Math.hypot(dx, dy);
            }
            assertEquals(18.0, arcLength, 0.02, "Page arc length must remain inextensible");
        }

        // Verify paper thickness separates front and reverse surfaces
        int midIdx = ((rows / 2) * stride + (cols / 2)) * 3;
        double sep = Math.hypot(back[midIdx] - front[midIdx], back[midIdx + 1] - front[midIdx + 1]);
        assertEquals(PageMesh.PAPER_THICKNESS, sep, 0.005, "Front and back faces must stay separated by paper thickness");
    }

    @Test
    void pageTurnStateMachinePreventsOverlappingTurnsAndSupportsForwardAndReverse() {
        PageMesh mesh = new PageMesh(17.5, 24.5);
        PageTurnController controller = new PageTurnController(mesh);
        PageAnimationManager animManager = new PageAnimationManager();
        animManager.registerController(controller);

        AtomicInteger completedCount = new AtomicInteger();
        AtomicBoolean lastCommitted = new AtomicBoolean();
        AtomicBoolean lastForward = new AtomicBoolean();

        controller.setCompletionListener((committed, forward) -> {
            completedCount.incrementAndGet();
            lastCommitted.set(committed);
            lastForward.set(forward);
        });

        assertEquals(PageTurnState.IDLE, controller.getState());
        assertTrue(controller.beginGrab(true, 1.0));
        assertEquals(PageTurnState.GRABBING, controller.getState());
        assertFalse(controller.beginGrab(false, -1.0), "Overlapping turns must be rejected");

        controller.dragTo(0.05, 1.0);
        assertEquals(PageTurnState.LIFTING, controller.getState());
        animManager.update(0.02);

        controller.dragTo(0.20, 1.0);
        assertEquals(PageTurnState.BENDING, controller.getState());
        for (int i = 0; i < 5; i++) {
            animManager.update(0.02);
        }

        controller.dragTo(0.55, 1.0);
        assertEquals(PageTurnState.CURLING, controller.getState());
        for (int i = 0; i < 12; i++) {
            animManager.update(0.02);
        }

        controller.releaseGrab();
        assertEquals(PageTurnState.ROTATING, controller.getState());

        for (int i = 0; i < 120; i++) {
            animManager.update(0.02);
        }

        assertEquals(PageTurnState.IDLE, controller.getState());
        assertEquals(1, completedCount.get());
        assertTrue(lastCommitted.get());
        assertTrue(lastForward.get());

        // Reverse turn left -> right
        assertTrue(controller.triggerAnimatedTurn(false, -0.6));
        assertEquals(PageTurnState.ROTATING, controller.getState());
        for (int i = 0; i < 120; i++) {
            animManager.update(0.02);
        }
        assertEquals(2, completedCount.get());
        assertTrue(lastCommitted.get());
        assertFalse(lastForward.get());
    }

    @Test
    void pageTextureManagerGeneratesReadableFrontAndReverseTextures() throws Exception {
        Book sample = new Book(
                "BK-P8", "Principia of Motion", "Dr. Vance", "Physics",
                "Desc", "Clothbound", 24, Color.rgb(40, 80, 120), 1, 8.0, 29.0, 24.0
        );
        PageTextureManager texManager = new PageTextureManager();

        CompletableFuture<Image[]> future = new CompletableFuture<>();
        Platform.runLater(() -> {
            Image front = texManager.getPageTexture(sample, 1, "Chapter 1", "Motion in curved paper sheets.", false);
            Image back = texManager.getPageTexture(sample, 2, null, "Reverse page text stays crisp and readable.", true);
            future.complete(new Image[]{front, back});
        });
        Image[] images = future.get(10, TimeUnit.SECONDS);

        assertNotNull(images[0]);
        assertNotNull(images[1]);
        assertEquals(512.0, images[0].getWidth(), 0.1);
        assertEquals(720.0, images[1].getHeight(), 0.1);
    }
}
