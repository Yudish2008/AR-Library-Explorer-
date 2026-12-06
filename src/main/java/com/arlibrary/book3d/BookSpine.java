package com.arlibrary.book3d;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;

/**
 * Center spine of the 3D hardcover book with subtle raised binding ribs
 * connecting the back cover, paper stack, and front cover.
 */
public final class BookSpine {

    private final Group rootGroup = new Group();

    public BookSpine(double spineWidth, double bookHeight, double spineThickness, Color coverColor) {
        PhongMaterial spineMat = new PhongMaterial(coverColor.darker());
        spineMat.setSpecularColor(Color.rgb(185, 165, 130));
        spineMat.setSpecularPower(24.0);

        PhongMaterial ribMat = new PhongMaterial(Color.rgb(206, 170, 92));
        ribMat.setSpecularColor(Color.rgb(255, 240, 195));
        ribMat.setSpecularPower(48.0);

        Box core = new Box(spineWidth, spineThickness, bookHeight);
        core.setTranslateY(-spineThickness / 2.0);
        core.setMaterial(spineMat);
        rootGroup.getChildren().add(core);

        double[] ribOffsetsZ = {-bookHeight * 0.34, -bookHeight * 0.12, bookHeight * 0.12, bookHeight * 0.34};
        for (double rz : ribOffsetsZ) {
            Cylinder rib = new Cylinder(0.24, spineWidth * 0.9);
            rib.setTranslateZ(rz);
            rib.setTranslateY(-spineThickness * 0.15);
            rib.getTransforms().add(new Rotate(90, Rotate.Z_AXIS));
            rib.setMaterial(ribMat);
            rootGroup.getChildren().add(rib);
        }
    }

    public Group getRootGroup() {
        return rootGroup;
    }
}
