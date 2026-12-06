package com.arlibrary.character;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;

/**
 * Articulated 3D boy character built from JavaFX 3D primitives and hierarchical joint pivots.
 * Standing height is ~148 cm with feet resting at Y = 0 and forward direction along +Z at yaw 0.
 */
public final class BoyCharacter {

    public static final double COLLISION_RADIUS = 24.0;
    public static final double EYE_HEIGHT = 132.0;

    private final Group rootGroup = new Group();
    private final Translate worldPosition = new Translate(0, 0, -840);
    private final Rotate bodyYaw = new Rotate(0, Rotate.Y_AXIS);
    private final Translate bodyVerticalOffset = new Translate(0, 0, 0);

    private final Group torsoGroup = new Group();
    private final Rotate torsoLean = new Rotate(0, Rotate.X_AXIS);

    private final Group headGroup = new Group();
    private final Rotate headPitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate headYaw = new Rotate(0, Rotate.Y_AXIS);

    private final Rotate leftShoulderPitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate leftElbowPitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate rightShoulderPitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate rightElbowPitch = new Rotate(0, Rotate.X_AXIS);

    private final Rotate leftHipPitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate leftKneePitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate rightHipPitch = new Rotate(0, Rotate.X_AXIS);
    private final Rotate rightKneePitch = new Rotate(0, Rotate.X_AXIS);

    private final Group carryAnchor = new Group();

    public BoyCharacter() {
        rootGroup.getTransforms().addAll(worldPosition, bodyYaw, bodyVerticalOffset);
        buildCharacterGeometry();
    }

    public Group getRootGroup() {
        return rootGroup;
    }

    public Group getCarryAnchor() {
        return carryAnchor;
    }

    public double getX() {
        return worldPosition.getX();
    }

    public double getY() {
        return worldPosition.getY();
    }

    public double getZ() {
        return worldPosition.getZ();
    }

    public double getYawDegrees() {
        return bodyYaw.getAngle();
    }

    public void setPosition(double x, double y, double z) {
        worldPosition.setX(x);
        worldPosition.setY(y);
        worldPosition.setZ(z);
    }

    public void setYawDegrees(double yawDegrees) {
        bodyYaw.setAngle(yawDegrees);
    }

    public void setBodyVerticalOffset(double offsetY) {
        bodyVerticalOffset.setY(offsetY);
    }

    public void setTorsoLean(double degrees) {
        torsoLean.setAngle(degrees);
    }

    public void setHeadAngles(double pitchDegrees, double yawDegrees) {
        headPitch.setAngle(pitchDegrees);
        headYaw.setAngle(yawDegrees);
    }

    public void setArmPose(boolean left, double shoulderDegrees, double elbowDegrees) {
        if (left) {
            leftShoulderPitch.setAngle(shoulderDegrees);
            leftElbowPitch.setAngle(elbowDegrees);
        } else {
            rightShoulderPitch.setAngle(shoulderDegrees);
            rightElbowPitch.setAngle(elbowDegrees);
        }
    }

    public void setLegPose(boolean left, double hipDegrees, double kneeDegrees) {
        if (left) {
            leftHipPitch.setAngle(hipDegrees);
            leftKneePitch.setAngle(kneeDegrees);
        } else {
            rightHipPitch.setAngle(hipDegrees);
            rightKneePitch.setAngle(kneeDegrees);
        }
    }

    private void buildCharacterGeometry() {
        PhongMaterial skinMat = material(Color.rgb(232, 188, 152), 18);
        PhongMaterial hairMat = material(Color.rgb(52, 36, 26), 12);
        PhongMaterial sweaterMat = material(Color.rgb(44, 86, 138), 10);
        PhongMaterial collarMat = material(Color.rgb(232, 236, 240), 8);
        PhongMaterial trousersMat = material(Color.rgb(66, 62, 58), 8);
        PhongMaterial shoeMat = material(Color.rgb(40, 34, 32), 20);
        PhongMaterial eyeMat = material(Color.rgb(28, 30, 36), 40);
        PhongMaterial backpackMat = material(Color.rgb(138, 68, 42), 10);

        // Pelvis / waist base at Y = -68
        Box pelvis = new Box(28, 12, 18);
        pelvis.setTranslateY(-70);
        pelvis.setMaterial(trousersMat);

        // Torso group pivoted at pelvis/waist (Y = -72)
        torsoGroup.setTranslateY(-72);
        torsoGroup.getTransforms().add(torsoLean);

        Box chest = new Box(32, 42, 20);
        chest.setTranslateY(-21);
        chest.setMaterial(sweaterMat);

        Cylinder collar = new Cylinder(9, 6);
        collar.setTranslateY(-43);
        collar.setMaterial(collarMat);

        Box backpack = new Box(24, 32, 10);
        backpack.setTranslateY(-22);
        backpack.setTranslateZ(-14);
        backpack.setMaterial(backpackMat);

        // Carry anchor in front of chest for carrying a book (Stage 5)
        carryAnchor.setTranslateX(0);
        carryAnchor.setTranslateY(-14);
        carryAnchor.setTranslateZ(24);

        // Head pivoted at neck (Y = -48 relative to torso)
        headGroup.setTranslateY(-48);
        headGroup.getTransforms().addAll(headYaw, headPitch);

        Cylinder neck = new Cylinder(5.5, 10);
        neck.setTranslateY(-3);
        neck.setMaterial(skinMat);

        Sphere head = new Sphere(13.5);
        head.setTranslateY(-16);
        head.setMaterial(skinMat);

        Sphere hairTop = new Sphere(14.0);
        hairTop.setTranslateY(-20);
        hairTop.setTranslateZ(-1.5);
        hairTop.setScaleY(0.88);
        hairTop.setMaterial(hairMat);

        Box hairFringe = new Box(18, 5, 6);
        hairFringe.setTranslateY(-25);
        hairFringe.setTranslateZ(10);
        hairFringe.setMaterial(hairMat);

        Sphere leftEye = new Sphere(1.9);
        leftEye.setTranslateX(-4.8);
        leftEye.setTranslateY(-16.5);
        leftEye.setTranslateZ(12.2);
        leftEye.setMaterial(eyeMat);

        Sphere rightEye = new Sphere(1.9);
        rightEye.setTranslateX(4.8);
        rightEye.setTranslateY(-16.5);
        rightEye.setTranslateZ(12.2);
        rightEye.setMaterial(eyeMat);

        Sphere nose = new Sphere(1.8);
        nose.setTranslateY(-13.8);
        nose.setTranslateZ(13.3);
        nose.setMaterial(skinMat);

        headGroup.getChildren().addAll(neck, head, hairTop, hairFringe, leftEye, rightEye, nose);

        // Arms attached to shoulders (Y = -38 relative to torso)
        Group leftArm = buildArm(-20, sweaterMat, skinMat, leftShoulderPitch, leftElbowPitch);
        Group rightArm = buildArm(20, sweaterMat, skinMat, rightShoulderPitch, rightElbowPitch);

        torsoGroup.getChildren().addAll(chest, collar, backpack, carryAnchor, headGroup, leftArm, rightArm);

        // Legs attached to hips at Y = -68 in character root space
        Group leftLeg = buildLeg(-9.5, trousersMat, shoeMat, leftHipPitch, leftKneePitch);
        Group rightLeg = buildLeg(9.5, trousersMat, shoeMat, rightHipPitch, rightKneePitch);

        rootGroup.getChildren().addAll(pelvis, torsoGroup, leftLeg, rightLeg);
    }

    private Group buildArm(
            double shoulderX,
            PhongMaterial sleeveMat,
            PhongMaterial skinMat,
            Rotate shoulderRotate,
            Rotate elbowRotate
    ) {
        Group shoulderPivot = new Group();
        shoulderPivot.setTranslateX(shoulderX);
        shoulderPivot.setTranslateY(-38);
        shoulderPivot.getTransforms().add(shoulderRotate);

        Sphere shoulderCap = new Sphere(5.5);
        shoulderCap.setMaterial(sleeveMat);

        Cylinder upperArm = new Cylinder(4.5, 24);
        upperArm.setTranslateY(12);
        upperArm.setMaterial(sleeveMat);

        Group elbowPivot = new Group();
        elbowPivot.setTranslateY(24);
        elbowPivot.getTransforms().add(elbowRotate);

        Cylinder forearm = new Cylinder(3.8, 22);
        forearm.setTranslateY(11);
        forearm.setMaterial(skinMat);

        Sphere hand = new Sphere(4.5);
        hand.setTranslateY(23);
        hand.setMaterial(skinMat);

        elbowPivot.getChildren().addAll(forearm, hand);
        shoulderPivot.getChildren().addAll(shoulderCap, upperArm, elbowPivot);
        return shoulderPivot;
    }

    private Group buildLeg(
            double hipX,
            PhongMaterial trousersMat,
            PhongMaterial shoeMat,
            Rotate hipRotate,
            Rotate kneeRotate
    ) {
        Group hipPivot = new Group();
        hipPivot.setTranslateX(hipX);
        hipPivot.setTranslateY(-68);
        hipPivot.getTransforms().add(hipRotate);

        Cylinder thigh = new Cylinder(5.8, 32);
        thigh.setTranslateY(16);
        thigh.setMaterial(trousersMat);

        Group kneePivot = new Group();
        kneePivot.setTranslateY(32);
        kneePivot.getTransforms().add(kneeRotate);

        Cylinder shin = new Cylinder(4.8, 30);
        shin.setTranslateY(15);
        shin.setMaterial(trousersMat);

        Box shoe = new Box(10.5, 6.5, 18.0);
        shoe.setTranslateY(32.5);
        shoe.setTranslateZ(3.5);
        shoe.setMaterial(shoeMat);

        kneePivot.getChildren().addAll(shin, shoe);
        hipPivot.getChildren().addAll(thigh, kneePivot);
        return hipPivot;
    }

    private static PhongMaterial material(Color color, double specularPower) {
        PhongMaterial mat = new PhongMaterial(color);
        mat.setSpecularColor(Color.rgb(90, 90, 90));
        mat.setSpecularPower(specularPower);
        return mat;
    }
}
