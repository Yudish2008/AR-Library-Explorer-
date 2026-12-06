package com.arlibrary.scene;

import com.arlibrary.utils.Configuration;
import javafx.scene.PerspectiveCamera;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;

/**
 * Controls the 3D {@link PerspectiveCamera} across third-person character follow,
 * free-roam library exploration, and open-book reading focus modes.
 */
public final class CameraController {

    public enum Mode {
        FOLLOW_TARGET,
        FREE_EXPLORE,
        BOOK_FOCUS
    }

    private final PerspectiveCamera camera;
    private final Translate position = new Translate(0, -185, -860);
    private final Rotate yawRotate = new Rotate(0, Rotate.Y_AXIS);
    private final Rotate pitchRotate = new Rotate(-15, Rotate.X_AXIS);

    private Mode mode = Mode.FOLLOW_TARGET;

    private double yawDegrees = 0.0;
    private double pitchDegrees = -15.0;

    private double targetX = 0.0;
    private double targetY = -185.0;
    private double targetZ = -860.0;
    private double targetYaw = 0.0;
    private double targetPitch = -15.0;

    private double followDistance = 230.0;
    private double followOrbitYaw = 0.0;
    private double followOrbitPitch = -16.0;

    private double bookFocusDistance = 42.0;
    private double bookFocusPitch = -64.0;

    private double minX = -650.0;
    private double maxX = 650.0;
    private double minY = -380.0;
    private double maxY = -35.0;
    private double minZ = -940.0;
    private double maxZ = 760.0;

    public CameraController() {
        this.camera = new PerspectiveCamera(true);
        this.camera.setFieldOfView(Configuration.CAMERA_FIELD_OF_VIEW);
        this.camera.setNearClip(Configuration.CAMERA_NEAR_CLIP);
        this.camera.setFarClip(Configuration.CAMERA_FAR_CLIP);
        this.camera.getTransforms().addAll(position, yawRotate, pitchRotate);
        applyImmediate();
    }

    public PerspectiveCamera getCamera() {
        return camera;
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public void toggleFollowOrFree() {
        if (mode == Mode.FOLLOW_TARGET) {
            mode = Mode.FREE_EXPLORE;
        } else {
            mode = Mode.FOLLOW_TARGET;
        }
    }

    public void focusOnOpenBook(double bookWorldX, double bookWorldY, double bookWorldZ, double facingYawDegrees) {
        mode = Mode.BOOK_FOCUS;
        double yawRad = Math.toRadians(facingYawDegrees);
        double pitchRad = Math.toRadians(bookFocusPitch);
        double cosPitch = Math.cos(pitchRad);

        double fx = Math.sin(yawRad) * cosPitch;
        double fy = -Math.sin(pitchRad);
        double fz = Math.cos(yawRad) * cosPitch;

        setTargetPose(
                bookWorldX - fx * bookFocusDistance,
                (bookWorldY - 1.5) - fy * bookFocusDistance,
                bookWorldZ - fz * bookFocusDistance,
                facingYawDegrees,
                bookFocusPitch
        );
    }

    public void setRoomBounds(double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        this.minZ = minZ;
        this.maxZ = maxZ;
        clampTargets();
        applyImmediate();
    }

    public void rotateBy(double deltaYaw, double deltaPitch) {
        if (mode == Mode.FOLLOW_TARGET) {
            followOrbitYaw = normalizeAngle(followOrbitYaw + deltaYaw);
            followOrbitPitch = clamp(followOrbitPitch + deltaPitch, -55.0, 12.0);
        } else if (mode == Mode.FREE_EXPLORE) {
            this.targetYaw = normalizeAngle(this.targetYaw + deltaYaw);
            this.targetPitch = clamp(this.targetPitch + deltaPitch, -65.0, 65.0);
        }
    }

    public void moveLocal(double forwardDelta, double strafeRightDelta, double verticalDelta) {
        if (mode != Mode.FREE_EXPLORE) {
            return;
        }
        double yawRad = Math.toRadians(targetYaw);
        double forwardX = Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);

        targetX += forwardX * forwardDelta + rightX * strafeRightDelta;
        targetZ += forwardZ * forwardDelta + rightZ * strafeRightDelta;
        targetY += verticalDelta;
        clampTargets();
    }

    public void zoomForward(double amount) {
        if (mode == Mode.FOLLOW_TARGET) {
            followDistance = clamp(followDistance - amount * 0.65, 110.0, 420.0);
        } else if (mode == Mode.BOOK_FOCUS) {
            bookFocusDistance = clamp(bookFocusDistance - amount * 0.08, 30.0, 72.0);
        } else {
            moveLocal(amount, 0.0, 0.0);
        }
    }

    public void updateFollowTarget(double subjectX, double subjectY, double subjectZ) {
        if (mode != Mode.FOLLOW_TARGET) {
            return;
        }
        double lookAtY = subjectY - 118.0;
        double yawRad = Math.toRadians(followOrbitYaw);
        double pitchRad = Math.toRadians(followOrbitPitch);

        double cosPitch = Math.cos(pitchRad);
        double forwardX = Math.sin(yawRad) * cosPitch;
        double forwardY = -Math.sin(pitchRad);
        double forwardZ = Math.cos(yawRad) * cosPitch;

        setTargetPose(
                subjectX - forwardX * followDistance,
                lookAtY - forwardY * followDistance,
                subjectZ - forwardZ * followDistance,
                followOrbitYaw,
                followOrbitPitch
        );
    }

    public void setTargetPose(double x, double y, double z, double yaw, double pitch) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        this.targetYaw = normalizeAngle(yaw);
        this.targetPitch = clamp(pitch, -80.0, 75.0);
        clampTargets();
    }

    public void snapToPose(double x, double y, double z, double yaw, double pitch) {
        setTargetPose(x, y, z, yaw, pitch);
        applyImmediate();
    }

    public void update(double deltaSeconds) {
        double alpha = Math.min(1.0, deltaSeconds * 10.0);
        position.setX(lerp(position.getX(), targetX, alpha));
        position.setY(lerp(position.getY(), targetY, alpha));
        position.setZ(lerp(position.getZ(), targetZ, alpha));

        yawDegrees = lerpAngle(yawDegrees, targetYaw, alpha);
        pitchDegrees = lerp(pitchDegrees, targetPitch, alpha);

        yawRotate.setAngle(yawDegrees);
        pitchRotate.setAngle(pitchDegrees);
    }

    public double getActiveControlYawDegrees() {
        return (mode == Mode.FOLLOW_TARGET) ? followOrbitYaw : yawDegrees;
    }

    public double getX() {
        return position.getX();
    }

    public double getY() {
        return position.getY();
    }

    public double getZ() {
        return position.getZ();
    }

    public double getYawDegrees() {
        return yawDegrees;
    }

    public double getPitchDegrees() {
        return pitchDegrees;
    }

    private void applyImmediate() {
        position.setX(targetX);
        position.setY(targetY);
        position.setZ(targetZ);
        yawDegrees = targetYaw;
        pitchDegrees = targetPitch;
        yawRotate.setAngle(yawDegrees);
        pitchRotate.setAngle(pitchDegrees);
    }

    private void clampTargets() {
        targetX = clamp(targetX, minX, maxX);
        targetY = clamp(targetY, minY, maxY);
        targetZ = clamp(targetZ, minZ, maxZ);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double lerpAngle(double current, double target, double t) {
        double diff = normalizeAngle(target - current);
        return normalizeAngle(current + diff * t);
    }

    private static double normalizeAngle(double angle) {
        double res = angle % 360.0;
        if (res > 180.0) {
            res -= 360.0;
        } else if (res < -180.0) {
            res += 360.0;
        }
        return res;
    }

    private static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
