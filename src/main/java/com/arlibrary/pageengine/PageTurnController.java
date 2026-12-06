package com.arlibrary.pageengine;

import javafx.scene.image.Image;

/**
 * Coordinates interactive and animated 3D page turns across the
 * {@link PageTurnState} lifecycle while preventing overlapping animations.
 */
public final class PageTurnController {

    @FunctionalInterface
    public interface TurnCompletionListener {
        void onTurnCompleted(boolean committed, boolean forwardRightToLeft);
    }

    private final PageMesh pageMesh;
    private final PageDeformer deformer = new PageDeformer();
    private final PageCurlPhysics physics = new PageCurlPhysics();

    private PageTurnState state = PageTurnState.IDLE;
    private boolean forwardTurn = true;
    private boolean willCommit = false;
    private TurnCompletionListener completionListener;

    public PageTurnController(PageMesh pageMesh) {
        this.pageMesh = pageMesh;
    }

    public PageTurnState getState() {
        return state;
    }

    public PageMesh getPageMesh() {
        return pageMesh;
    }

    public PageCurlPhysics getPhysics() {
        return physics;
    }

    public boolean isBusy() {
        return state != PageTurnState.IDLE;
    }

    public boolean isForwardTurn() {
        return forwardTurn;
    }

    public void setCompletionListener(TurnCompletionListener completionListener) {
        this.completionListener = completionListener;
    }

    public void setTurnPageTextures(Image frontFaceImage, Image backFaceImage) {
        pageMesh.setFrontImage(frontFaceImage);
        pageMesh.setBackImage(backFaceImage);
    }

    public boolean beginGrab(boolean forwardRightToLeft, double cornerBias) {
        if (isBusy()) {
            return false;
        }
        this.forwardTurn = forwardRightToLeft;
        this.willCommit = false;
        this.state = PageTurnState.GRABBING;

        double startProgress = forwardRightToLeft ? 0.0 : 1.0;
        physics.beginDrag(startProgress, cornerBias);
        deformCurrentMesh();
        pageMesh.setVisible(true);
        return true;
    }

    public void dragTo(double normalizedPullFromOrigin, double cornerBias) {
        if (!physics.isDragging()) {
            return;
        }
        double pull = Math.max(0.0, Math.min(1.0, normalizedPullFromOrigin));
        double targetProgress = forwardTurn ? pull : (1.0 - pull);
        physics.updateDragTarget(targetProgress, cornerBias);

        if (pull < 0.08) {
            state = PageTurnState.LIFTING;
        } else if (pull < 0.28) {
            state = PageTurnState.BENDING;
        } else {
            state = PageTurnState.CURLING;
        }
    }

    public void releaseGrab() {
        if (!physics.isDragging()) {
            return;
        }
        this.willCommit = physics.releaseDrag(forwardTurn);
        this.state = PageTurnState.ROTATING;
    }

    public boolean triggerAnimatedTurn(boolean forwardRightToLeft, double cornerBias) {
        if (isBusy()) {
            return false;
        }
        this.forwardTurn = forwardRightToLeft;
        this.willCommit = true;
        this.state = PageTurnState.ROTATING;

        physics.launchAnimatedTurn(forwardRightToLeft, cornerBias);
        deformCurrentMesh();
        pageMesh.setVisible(true);
        return true;
    }

    public void cancelImmediate() {
        physics.resetAtRest(false);
        pageMesh.setVisible(false);
        state = PageTurnState.IDLE;
    }

    public void update(double deltaSeconds) {
        if (state == PageTurnState.IDLE) {
            return;
        }

        physics.step(deltaSeconds);
        deformCurrentMesh();

        if (!physics.isDragging()) {
            double remaining = Math.abs(physics.getTargetProgress() - physics.getProgress());
            if (state == PageTurnState.ROTATING && remaining < 0.08) {
                state = PageTurnState.SETTLING;
            }
            if (physics.isSettled()) {
                state = PageTurnState.COMPLETED;
                pageMesh.setVisible(false);
                boolean committed = willCommit;
                boolean wasForward = forwardTurn;
                state = PageTurnState.IDLE;
                if (completionListener != null) {
                    completionListener.onTurnCompleted(committed, wasForward);
                }
            }
        }
    }

    private void deformCurrentMesh() {
        deformer.deform(
                pageMesh,
                physics.getProgress(),
                physics.getCornerBias(),
                physics.getLiftAmount(),
                physics.getCurlIntensity(),
                physics.getElasticWave()
        );
    }
}
