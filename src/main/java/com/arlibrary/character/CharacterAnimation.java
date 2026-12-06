package com.arlibrary.character;

/**
 * Computes smooth procedural skeletal joint angles for {@link BoyCharacter}
 * across all character states (entering, idle, walking, carrying, picking up, sitting, reading).
 */
public final class CharacterAnimation {

    private double cycleTime = 0.0;
    private double sitBlend = 0.0;
    private double carryBlend = 0.0;

    public void update(BoyCharacter character, CharacterState state, boolean isMoving, double deltaSeconds) {
        cycleTime += deltaSeconds;

        boolean sittingState = (state == CharacterState.SITTING || state == CharacterState.READING);
        boolean carryingState = (state == CharacterState.CARRYING);

        sitBlend = moveToward(sitBlend, sittingState ? 1.0 : 0.0, deltaSeconds * 4.5);
        carryBlend = moveToward(carryBlend, carryingState ? 1.0 : 0.0, deltaSeconds * 6.0);

        if (sitBlend > 0.01) {
            applySittingAndReadingPose(character, state);
            return;
        }

        if (isMoving || state == CharacterState.WALKING || state == CharacterState.ENTERING) {
            applyWalkCycle(character, carryBlend);
        } else if (state == CharacterState.PICKING_UP) {
            applyPickupPose(character);
        } else {
            applyIdlePose(character, carryBlend);
        }
    }

    private void applyIdlePose(BoyCharacter character, double carry) {
        double breathe = Math.sin(cycleTime * 2.1);
        double glance = Math.sin(cycleTime * 0.85) * 6.0;

        character.setBodyVerticalOffset(0.0);
        character.setTorsoLean(breathe * 1.1);
        character.setHeadAngles(breathe * 1.5, glance);

        character.setLegPose(true, 0.0, 0.0);
        character.setLegPose(false, 0.0, 0.0);

        double baseShoulder = breathe * 1.8;
        double carryShoulder = 44.0;
        double carryElbow = 52.0;

        character.setArmPose(true, lerp(baseShoulder, carryShoulder, carry), lerp(6.0, carryElbow, carry));
        character.setArmPose(false, lerp(-baseShoulder, carryShoulder, carry), lerp(6.0, carryElbow, carry));
    }

    private void applyWalkCycle(BoyCharacter character, double carry) {
        double phase = cycleTime * 8.2;
        double swing = Math.sin(phase);
        double strideBob = -Math.abs(Math.cos(phase)) * 2.4;

        double leftHip = swing * 32.0;
        double rightHip = -swing * 32.0;
        double leftKnee = -Math.max(0.0, -swing) * 34.0 - 6.0;
        double rightKnee = -Math.max(0.0, swing) * 34.0 - 6.0;

        character.setBodyVerticalOffset(strideBob);
        character.setTorsoLean(4.5);
        character.setHeadAngles(-2.0, Math.sin(phase * 0.5) * 2.5);

        character.setLegPose(true, leftHip, leftKnee);
        character.setLegPose(false, rightHip, rightKnee);

        double walkLeftShoulder = -swing * 26.0;
        double walkRightShoulder = swing * 26.0;
        double walkLeftElbow = Math.max(4.0, swing * 18.0 + 8.0);
        double walkRightElbow = Math.max(4.0, -swing * 18.0 + 8.0);

        double carryShoulder = 46.0 + Math.sin(phase * 2.0) * 1.5;
        double carryElbow = 54.0;

        character.setArmPose(true, lerp(walkLeftShoulder, carryShoulder, carry), lerp(walkLeftElbow, carryElbow, carry));
        character.setArmPose(false, lerp(walkRightShoulder, carryShoulder, carry), lerp(walkRightElbow, carryElbow, carry));
    }

    private void applyPickupPose(BoyCharacter character) {
        character.setBodyVerticalOffset(4.0);
        character.setTorsoLean(16.0);
        character.setHeadAngles(-12.0, 0.0);
        character.setLegPose(true, 10.0, -14.0);
        character.setLegPose(false, -8.0, -10.0);
        character.setArmPose(true, 56.0, 28.0);
        character.setArmPose(false, 56.0, 28.0);
    }

    private void applySittingAndReadingPose(BoyCharacter character, CharacterState state) {
        double readingLean = (state == CharacterState.READING) ? 14.0 : 4.0;
        double headTilt = (state == CharacterState.READING) ? -22.0 : -4.0;
        double breathe = Math.sin(cycleTime * 1.7) * 0.8;

        // +15 cm brings hip pivot (-68 + 15 = -53) so thighs rest directly on the -49 chair seat top
        character.setBodyVerticalOffset(sitBlend * 15.0);
        character.setTorsoLean(sitBlend * (readingLean + breathe));
        character.setHeadAngles(sitBlend * headTilt, 0.0);

        character.setLegPose(true, sitBlend * 88.0, sitBlend * -86.0);
        character.setLegPose(false, sitBlend * 88.0, sitBlend * -86.0);

        double shoulder = (state == CharacterState.READING) ? 50.0 : 28.0;
        double elbow = (state == CharacterState.READING) ? 34.0 : 48.0;
        character.setArmPose(true, sitBlend * shoulder, sitBlend * elbow);
        character.setArmPose(false, sitBlend * shoulder, sitBlend * elbow);
    }

    private static double moveToward(double current, double target, double maxDelta) {
        if (Math.abs(target - current) <= maxDelta) {
            return target;
        }
        return current + Math.signum(target - current) * maxDelta;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
