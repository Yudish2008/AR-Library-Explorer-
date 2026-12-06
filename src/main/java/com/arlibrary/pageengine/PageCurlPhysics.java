package com.arlibrary.pageengine;

/**
 * Pure-Java spring-damper and gravity settling simulation for realistic 3D page turns.
 * Computes smooth progress, angular velocity, corner curl intensity, lift height,
 * and damped elastic settling oscillations.
 */
public final class PageCurlPhysics {

    private double progress = 0.0;
    private double targetProgress = 0.0;
    private double velocity = 0.0;

    private double cornerBias = 0.7;
    private double liftAmount = 0.0;
    private double targetLift = 0.0;

    private double curlIntensity = 1.0;
    private double elasticWave = 0.0;
    private double elasticVelocity = 0.0;

    private boolean dragging = false;
    private boolean commitToLeft = true;

    public double getProgress() {
        return progress;
    }

    public double getTargetProgress() {
        return targetProgress;
    }

    public double getVelocity() {
        return velocity;
    }

    public double getCornerBias() {
        return cornerBias;
    }

    public double getLiftAmount() {
        return liftAmount;
    }

    public double getCurlIntensity() {
        return curlIntensity;
    }

    public double getElasticWave() {
        return elasticWave;
    }

    public boolean isDragging() {
        return dragging;
    }

    public boolean isCommitToLeft() {
        return commitToLeft;
    }

    public void resetAtRest(boolean onLeftSide) {
        this.progress = onLeftSide ? 1.0 : 0.0;
        this.targetProgress = this.progress;
        this.velocity = 0.0;
        this.liftAmount = 0.0;
        this.targetLift = 0.0;
        this.curlIntensity = 1.0;
        this.elasticWave = 0.0;
        this.elasticVelocity = 0.0;
        this.dragging = false;
    }

    public void beginDrag(double startProgress, double cornerBias) {
        this.progress = clamp(startProgress, 0.0, 1.0);
        this.targetProgress = this.progress;
        this.velocity = 0.0;
        this.cornerBias = clamp(cornerBias, -1.0, 1.0);
        this.targetLift = 0.85;
        this.curlIntensity = 1.05;
        this.elasticWave = 0.0;
        this.elasticVelocity = 0.0;
        this.dragging = true;
    }

    public void updateDragTarget(double draggedProgress, double cornerBias) {
        double nextTarget = clamp(draggedProgress, 0.0, 1.0);
        this.cornerBias = clamp(cornerBias, -1.0, 1.0);
        this.targetProgress = nextTarget;
        this.targetLift = 0.35 + 0.65 * Math.sin(Math.PI * nextTarget);
        this.curlIntensity = 0.90 + 0.35 * Math.sin(Math.PI * nextTarget);
    }

    /**
     * Releases an interactive drag and decides based on progress and swipe velocity
     * whether to complete the turn or settle back onto the origin side.
     */
    public boolean releaseDrag(boolean startedFromRight) {
        this.dragging = false;
        this.targetLift = 0.0;
        if (startedFromRight) {
            this.commitToLeft = (progress + velocity * 0.12) >= 0.34;
        } else {
            this.commitToLeft = (progress + velocity * 0.12) > 0.66;
        }
        this.targetProgress = commitToLeft ? 1.0 : 0.0;
        return (startedFromRight && commitToLeft) || (!startedFromRight && !commitToLeft);
    }

    public void launchAnimatedTurn(boolean forwardRightToLeft, double cornerBias) {
        this.progress = forwardRightToLeft ? 0.0 : 1.0;
        this.commitToLeft = forwardRightToLeft;
        this.targetProgress = forwardRightToLeft ? 1.0 : 0.0;
        this.velocity = forwardRightToLeft ? 1.6 : -1.6;
        this.cornerBias = clamp(cornerBias, -1.0, 1.0);
        this.liftAmount = 0.75;
        this.targetLift = 0.0;
        this.curlIntensity = 1.15;
        this.elasticWave = 0.0;
        this.elasticVelocity = 0.0;
        this.dragging = false;
    }

    public void step(double deltaSeconds) {
        double dt = Math.min(0.033, Math.max(0.001, deltaSeconds));

        if (dragging) {
            double prev = progress;
            double followRate = Math.min(1.0, dt * 22.0);
            progress = progress + (targetProgress - progress) * followRate;
            velocity = (progress - prev) / dt;
            liftAmount = liftAmount + (targetLift - liftAmount) * Math.min(1.0, dt * 14.0);
            return;
        }

        // Spring-damper + gravity settling toward targetProgress (0.0 or 1.0)
        double stiffness = 24.0;
        double damping = 8.4;
        double gravityBias = (progress < 0.5) ? -1.8 : 1.8;

        double error = targetProgress - progress;
        double accel = error * stiffness - velocity * damping + gravityBias * (1.0 - Math.abs(error));

        velocity += accel * dt;
        double prevProgress = progress;
        progress += velocity * dt;

        // Trigger damped elastic paper settle pulse when touching down on target stack
        if ((prevProgress < 0.995 && progress >= 0.995) || (prevProgress > 0.005 && progress <= 0.005)) {
            elasticVelocity = -Math.signum(velocity) * 2.4;
        }

        if (progress >= 1.0) {
            progress = 1.0;
            if (velocity > 0.0) {
                velocity = 0.0;
            }
        } else if (progress <= 0.0) {
            progress = 0.0;
            if (velocity < 0.0) {
                velocity = 0.0;
            }
        }

        liftAmount = Math.max(0.0, liftAmount - dt * 2.4);

        // Damped harmonic paper flutter during settling
        double waveSpring = -58.0 * elasticWave - 9.5 * elasticVelocity;
        elasticVelocity += waveSpring * dt;
        elasticWave += elasticVelocity * dt;
    }

    public boolean isSettled() {
        if (dragging) {
            return false;
        }
        return Math.abs(targetProgress - progress) < 0.003
                && Math.abs(velocity) < 0.02
                && Math.abs(elasticWave) < 0.015
                && Math.abs(elasticVelocity) < 0.05;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
