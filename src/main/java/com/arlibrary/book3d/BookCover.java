package com.arlibrary.book3d;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.transform.Rotate;

/**
 * Represents one hardcover board (front or back) hinged along the center spine
 * with an embossed cloth/leather board and subtle metallic corner trim.
 */
public final class BookCover {

    public static final double COVER_THICKNESS = 0.45;

    private final Group hingeGroup = new Group();
    private final Rotate hingeRotate = new Rotate(0, Rotate.Z_AXIS);
    private final Box board;
    private final Box trimBorder;

    public BookCover(
            double coverWidth,
            double coverHeight,
            Color coverColor,
            boolean isFrontCover
    ) {
        hingeGroup.getTransforms().add(hingeRotate);

        PhongMaterial boardMat = new PhongMaterial(coverColor);
        boardMat.setSpecularColor(Color.rgb(185, 165, 130));
        boardMat.setSpecularPower(24.0);

        PhongMaterial foilMat = new PhongMaterial(Color.rgb(206, 170, 92));
        foilMat.setSpecularColor(Color.rgb(255, 240, 195));
        foilMat.setSpecularPower(48.0);

        board = new Box(coverWidth, COVER_THICKNESS, coverHeight);
        board.setTranslateX(coverWidth / 2.0);
        board.setTranslateY(-COVER_THICKNESS / 2.0);
        board.setMaterial(boardMat);

        trimBorder = new Box(coverWidth - 2.2, 0.08, coverHeight - 2.2);
        trimBorder.setTranslateX(coverWidth / 2.0);
        trimBorder.setTranslateY(isFrontCover ? -COVER_THICKNESS - 0.03 : 0.03);
        trimBorder.setMaterial(foilMat);

        hingeGroup.getChildren().addAll(board, trimBorder);
    }

    public Group getHingeGroup() {
        return hingeGroup;
    }

    /**
     * Sets hinge angle in degrees around the spine Z-axis.
     * {@code 0} lies flat on the right (+X); {@code -180} folds flat to the left (-X).
     */
    public void setHingeAngle(double degrees) {
        hingeRotate.setAngle(degrees);
    }

    public double getHingeAngle() {
        return hingeRotate.getAngle();
    }

    public void setOffsetY(double y) {
        hingeGroup.setTranslateY(y);
    }
}
