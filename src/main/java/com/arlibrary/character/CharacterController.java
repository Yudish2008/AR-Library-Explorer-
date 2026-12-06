package com.arlibrary.character;

import com.arlibrary.utils.CollisionDetector;

/**
 * Controls the 3D boy's state machine, entrance sequence, WASD movement,
 * timed pickup animation, carrying state, seated reading state, and collision resolution.
 */
public final class CharacterController {

    private static final double WALK_SPEED = 175.0;
    private static final double TURN_SPEED_DEGREES = 540.0;
    private static final double ENTRANCE_START_Z = -860.0;
    private static final double ENTRANCE_END_Z = -635.0;
    private static final double PICKUP_DURATION_SECONDS = 0.36;

    private final BoyCharacter character;
    private final CharacterAnimation animation = new CharacterAnimation();
    private final CollisionDetector collisionDetector;

    private CharacterState state = CharacterState.ENTERING;
    private boolean carryingBook = false;
    private boolean moveForward;
    private boolean moveBackward;
    private boolean moveLeft;
    private boolean moveRight;

    private double pickupTimer = 0.0;
    private Runnable onPickupComplete;

    public CharacterController(BoyCharacter character, CollisionDetector collisionDetector) {
        this.character = character;
        this.collisionDetector = collisionDetector;
        this.character.setPosition(0, 0, ENTRANCE_START_Z);
        this.character.setYawDegrees(0);
    }

    public BoyCharacter getCharacter() {
        return character;
    }

    public CharacterState getState() {
        return state;
    }

    public boolean isSeated() {
        return state == CharacterState.SITTING || state == CharacterState.READING;
    }

    public boolean isCarryingBook() {
        return carryingBook;
    }

    public void setCarryingBook(boolean carryingBook) {
        this.carryingBook = carryingBook;
        if (!isSeated()
                && state != CharacterState.ENTERING
                && state != CharacterState.PICKING_UP) {
            state = carryingBook ? CharacterState.CARRYING : CharacterState.IDLE;
        }
    }

    /**
     * Faces the target world XZ coordinate and plays a short pickup reach animation
     * before invoking {@code onComplete}.
     */
    public void startPickupAnimation(double targetX, double targetZ, Runnable onComplete) {
        if (state == CharacterState.ENTERING || state == CharacterState.PICKING_UP || isSeated()) {
            return;
        }
        double dx = targetX - character.getX();
        double dz = targetZ - character.getZ();
        if (Math.hypot(dx, dz) > 1.0) {
            character.setYawDegrees(Math.toDegrees(Math.atan2(dx, dz)));
        }
        clearMovementInputs();
        this.state = CharacterState.PICKING_UP;
        this.pickupTimer = PICKUP_DURATION_SECONDS;
        this.onPickupComplete = onComplete;
    }

    public void setMovementInputs(boolean forward, boolean backward, boolean left, boolean right) {
        this.moveForward = forward;
        this.moveBackward = backward;
        this.moveLeft = left;
        this.moveRight = right;
    }

    public void clearMovementInputs() {
        setMovementInputs(false, false, false, false);
    }

    public void enterSittingState(double seatX, double seatZ, double facingYawDegrees, boolean reading) {
        clearMovementInputs();
        character.setPosition(seatX, 0, seatZ);
        character.setYawDegrees(facingYawDegrees);
        state = reading ? CharacterState.READING : CharacterState.SITTING;
    }

    public void setReadingPose(boolean reading) {
        if (isSeated()) {
            state = reading ? CharacterState.READING : CharacterState.SITTING;
        }
    }

    public void standUp(double standX, double standZ) {
        character.setPosition(standX, 0, standZ);
        state = carryingBook ? CharacterState.CARRYING : CharacterState.IDLE;
    }

    public void update(double deltaSeconds, double cameraYawDegrees) {
        if (state == CharacterState.ENTERING) {
            updateEntranceSequence(deltaSeconds);
            return;
        }

        if (state == CharacterState.PICKING_UP) {
            pickupTimer -= deltaSeconds;
            animation.update(character, CharacterState.PICKING_UP, false, deltaSeconds);
            if (pickupTimer <= 0.0) {
                state = carryingBook ? CharacterState.CARRYING : CharacterState.IDLE;
                Runnable callback = onPickupComplete;
                onPickupComplete = null;
                if (callback != null) {
                    callback.run();
                }
            }
            return;
        }

        if (isSeated()) {
            animation.update(character, state, false, deltaSeconds);
            return;
        }

        double inputForward = (moveForward ? 1.0 : 0.0) - (moveBackward ? 1.0 : 0.0);
        double inputRight = (moveRight ? 1.0 : 0.0) - (moveLeft ? 1.0 : 0.0);

        boolean moving = false;
        if (inputForward != 0.0 || inputRight != 0.0) {
            double yawRad = Math.toRadians(cameraYawDegrees);
            double fwdX = Math.sin(yawRad);
            double fwdZ = Math.cos(yawRad);
            double rightX = Math.cos(yawRad);
            double rightZ = -Math.sin(yawRad);

            double dirX = fwdX * inputForward + rightX * inputRight;
            double dirZ = fwdZ * inputForward + rightZ * inputRight;
            double len = Math.hypot(dirX, dirZ);

            if (len > 1e-5) {
                dirX /= len;
                dirZ /= len;

                double targetYaw = Math.toDegrees(Math.atan2(dirX, dirZ));
                double nextYaw = rotateToward(character.getYawDegrees(), targetYaw, TURN_SPEED_DEGREES * deltaSeconds);
                character.setYawDegrees(nextYaw);

                double step = WALK_SPEED * deltaSeconds;
                double nextX = character.getX() + dirX * step;
                double nextZ = character.getZ() + dirZ * step;

                double[] resolved = collisionDetector.resolveMovement(
                        character.getX(),
                        character.getZ(),
                        nextX,
                        nextZ,
                        BoyCharacter.COLLISION_RADIUS
                );

                double movedDist = Math.hypot(resolved[0] - character.getX(), resolved[1] - character.getZ());
                character.setPosition(resolved[0], 0, resolved[1]);
                moving = movedDist > 0.05;
            }
        }

        if (carryingBook) {
            state = CharacterState.CARRYING;
        } else {
            state = moving ? CharacterState.WALKING : CharacterState.IDLE;
        }

        animation.update(character, state, moving, deltaSeconds);
    }

    private void updateEntranceSequence(double deltaSeconds) {
        double nextZ = character.getZ() + (WALK_SPEED * 0.85) * deltaSeconds;
        if (nextZ >= ENTRANCE_END_Z) {
            character.setPosition(0, 0, ENTRANCE_END_Z);
            state = carryingBook ? CharacterState.CARRYING : CharacterState.IDLE;
            animation.update(character, state, false, deltaSeconds);
        } else {
            character.setPosition(0, 0, nextZ);
            animation.update(character, CharacterState.ENTERING, true, deltaSeconds);
        }
    }

    private static double rotateToward(double current, double target, double maxDelta) {
        double diff = ((target - current + 540.0) % 360.0) - 180.0;
        if (Math.abs(diff) <= maxDelta) {
            return target;
        }
        return current + Math.signum(diff) * maxDelta;
    }
}
