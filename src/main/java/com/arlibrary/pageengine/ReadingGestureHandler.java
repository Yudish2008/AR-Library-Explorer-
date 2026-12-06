package com.arlibrary.pageengine;

import com.arlibrary.book3d.Book3DModel;
import com.arlibrary.scene.CameraController;
import javafx.geometry.Point3D;
import javafx.scene.Node;
import javafx.scene.SubScene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.input.TouchEvent;
import javafx.scene.input.TouchPoint;

/**
 * Handles interactive 3D page grabbing, dragging, curling, and release swiping
 * via both mouse and touch input when the camera is focused on the open book.
 */
public final class ReadingGestureHandler {

    /**
     * Supplies page textures and handles spread state transitions when a turn starts or finishes.
     */
    public interface TurnLifecycleDelegate {
        boolean canTurn(boolean forwardRightToLeft);

        void onTurnStarting(boolean forwardRightToLeft, PageTurnController controller, Book3DModel bookModel);

        void onTurnFinished(boolean committed, boolean forwardRightToLeft, Book3DModel bookModel);
    }

    private SubScene attachedSubScene;
    private CameraController cameraController;
    private Book3DModel activeBookModel;
    private TurnLifecycleDelegate delegate;

    private boolean gestureActive = false;
    private boolean gestureForward = true;
    private double pressSceneX;
    private double pressSceneY;
    private double initialCornerBias;
    private int activeTouchId = -1;

    public void attach(SubScene subScene, CameraController cameraController) {
        this.attachedSubScene = subScene;
        this.cameraController = cameraController;

        subScene.addEventHandler(MouseEvent.MOUSE_PRESSED, this::onMousePressed);
        subScene.addEventHandler(MouseEvent.MOUSE_DRAGGED, this::onMouseDragged);
        subScene.addEventHandler(MouseEvent.MOUSE_RELEASED, this::onMouseReleased);

        subScene.addEventHandler(TouchEvent.TOUCH_PRESSED, this::onTouchPressed);
        subScene.addEventHandler(TouchEvent.TOUCH_MOVED, this::onTouchMoved);
        subScene.addEventHandler(TouchEvent.TOUCH_RELEASED, this::onTouchReleased);
    }

    public void setActiveBookModel(Book3DModel activeBookModel) {
        this.activeBookModel = activeBookModel;
        this.gestureActive = false;
        this.activeTouchId = -1;
    }

    public void setTurnLifecycleDelegate(TurnLifecycleDelegate delegate) {
        this.delegate = delegate;
    }

    public boolean isGestureActive() {
        return gestureActive;
    }

    public boolean triggerKeyboardTurn(boolean forwardRightToLeft) {
        if (!isBookInteractionReady()) {
            return false;
        }
        PageTurnController controller = activeBookModel.getPageTurnController();
        if (controller.isBusy()) {
            return false;
        }
        if (delegate != null && !delegate.canTurn(forwardRightToLeft)) {
            return false;
        }
        prepareTurnCallbacks(controller);
        if (delegate != null) {
            delegate.onTurnStarting(forwardRightToLeft, controller, activeBookModel);
        }
        return controller.triggerAnimatedTurn(forwardRightToLeft, 0.72);
    }

    /**
     * Programmatic grab/drag entry point (also used for deterministic verification tests).
     */
    public boolean startInteractiveGrab(boolean forwardRightToLeft, double cornerBias, double sceneX, double sceneY) {
        if (!isBookInteractionReady()) {
            return false;
        }
        PageTurnController controller = activeBookModel.getPageTurnController();
        if (controller.isBusy()) {
            return false;
        }
        if (delegate != null && !delegate.canTurn(forwardRightToLeft)) {
            return false;
        }

        prepareTurnCallbacks(controller);
        if (delegate != null) {
            delegate.onTurnStarting(forwardRightToLeft, controller, activeBookModel);
        }
        boolean started = controller.beginGrab(forwardRightToLeft, cornerBias);
        if (started) {
            this.gestureActive = true;
            this.gestureForward = forwardRightToLeft;
            this.initialCornerBias = cornerBias;
            this.pressSceneX = sceneX;
            this.pressSceneY = sceneY;
        }
        return started;
    }

    public void updateInteractiveDrag(double sceneX, double sceneY) {
        if (!gestureActive || activeBookModel == null || attachedSubScene == null) {
            return;
        }
        double swipeSpan = Math.max(240.0, attachedSubScene.getWidth() * 0.42);
        double dx = sceneX - pressSceneX;
        double pull = gestureForward ? (-dx / swipeSpan) : (dx / swipeSpan);
        pull = Math.max(0.02, Math.min(1.0, pull));

        double height = Math.max(200.0, attachedSubScene.getHeight());
        double verticalRatio = (height * 0.5 - sceneY) / (height * 0.38);
        double dynamicBias = clamp(initialCornerBias * 0.65 + verticalRatio * 0.35, -1.0, 1.0);

        activeBookModel.getPageTurnController().dragTo(pull, dynamicBias);
    }

    public void endInteractiveGrab() {
        if (!gestureActive || activeBookModel == null) {
            return;
        }
        gestureActive = false;
        activeBookModel.getPageTurnController().releaseGrab();
    }

    private void onMousePressed(MouseEvent event) {
        if (event.getButton() != MouseButton.PRIMARY || !isBookInteractionReady()) {
            return;
        }
        GrabInfo grab = classifyPointerPress(event.getPickResult(), event.getSceneX(), event.getSceneY());
        if (grab != null && startInteractiveGrab(grab.forward(), grab.cornerBias(), event.getSceneX(), event.getSceneY())) {
            event.consume();
        }
    }

    private void onMouseDragged(MouseEvent event) {
        if (!gestureActive) {
            return;
        }
        updateInteractiveDrag(event.getSceneX(), event.getSceneY());
        event.consume();
    }

    private void onMouseReleased(MouseEvent event) {
        if (!gestureActive) {
            return;
        }
        endInteractiveGrab();
        event.consume();
    }

    private void onTouchPressed(TouchEvent event) {
        if (activeTouchId != -1 || !isBookInteractionReady()) {
            return;
        }
        TouchPoint tp = event.getTouchPoint();
        GrabInfo grab = classifyPointerPress(tp.getPickResult(), tp.getSceneX(), tp.getSceneY());
        if (grab != null && startInteractiveGrab(grab.forward(), grab.cornerBias(), tp.getSceneX(), tp.getSceneY())) {
            activeTouchId = tp.getId();
            event.consume();
        }
    }

    private void onTouchMoved(TouchEvent event) {
        if (!gestureActive || activeTouchId == -1) {
            return;
        }
        for (TouchPoint tp : event.getTouchPoints()) {
            if (tp.getId() == activeTouchId) {
                updateInteractiveDrag(tp.getSceneX(), tp.getSceneY());
                event.consume();
                break;
            }
        }
    }

    private void onTouchReleased(TouchEvent event) {
        if (!gestureActive || activeTouchId == -1) {
            return;
        }
        if (event.getTouchPoint().getId() == activeTouchId) {
            activeTouchId = -1;
            endInteractiveGrab();
            event.consume();
        }
    }

    private boolean isBookInteractionReady() {
        return cameraController != null
                && cameraController.getMode() == CameraController.Mode.BOOK_FOCUS
                && activeBookModel != null
                && activeBookModel.isFullyOpen();
    }

    private void prepareTurnCallbacks(PageTurnController controller) {
        controller.setCompletionListener((committed, forward) -> {
            if (delegate != null && activeBookModel != null) {
                delegate.onTurnFinished(committed, forward, activeBookModel);
            }
        });
    }

    private GrabInfo classifyPointerPress(PickResult pickResult, double sceneX, double sceneY) {
        if (attachedSubScene == null || activeBookModel == null) {
            return null;
        }

        if (pickResult != null) {
            Node hit = pickResult.getIntersectedNode();
            Point3D local = pickResult.getIntersectedPoint();
            if (hit == activeBookModel.getRightPage().getTopPageSurface() && local != null) {
                double bias = computeCornerBiasFromLocalZ(local.getZ());
                return new GrabInfo(true, bias);
            }
            if (hit == activeBookModel.getLeftPage().getTopPageSurface() && local != null) {
                double bias = computeCornerBiasFromLocalZ(local.getZ());
                return new GrabInfo(false, bias);
            }
        }

        double width = Math.max(1.0, attachedSubScene.getWidth());
        double height = Math.max(1.0, attachedSubScene.getHeight());
        boolean rightHalf = sceneX >= width * 0.5;
        double verticalBias = clamp((height * 0.5 - sceneY) / (height * 0.32), -1.0, 1.0);
        return new GrabInfo(rightHalf, verticalBias);
    }

    private static double computeCornerBiasFromLocalZ(double localZ) {
        double normalized = clamp(localZ / (Book3DModel.PAGE_HEIGHT * 0.45), -1.0, 1.0);
        if (Math.abs(normalized) > 0.42) {
            return Math.signum(normalized) * Math.max(0.75, Math.abs(normalized));
        }
        return normalized;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record GrabInfo(boolean forward, double cornerBias) {
    }
}
