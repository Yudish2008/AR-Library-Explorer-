package com.arlibrary.book3d;

import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;

/**
 * Represents one side (left or right) of the 3D open book's resting paper stack
 * and visible top reading page surface with procedural paper-edge striations.
 */
public final class BookPage {

    private static final PhongMaterial SHARED_PAPER_EDGE_MATERIAL = createLayeredPaperEdgeMaterial();

    private final Group rootGroup = new Group();
    private final Box paperStack;
    private final MeshView topPageSurface;
    private final PhongMaterial topPageMaterial;
    private final double maxStackThickness;

    public BookPage(
            double pageWidth,
            double pageHeight,
            double maxStackThickness,
            boolean leftSide
    ) {
        this.maxStackThickness = maxStackThickness;

        paperStack = new Box(pageWidth, maxStackThickness, pageHeight);
        paperStack.setTranslateX(leftSide ? -pageWidth / 2.0 : pageWidth / 2.0);
        paperStack.setTranslateY(-BookCover.COVER_THICKNESS - maxStackThickness / 2.0);
        paperStack.setMaterial(SHARED_PAPER_EDGE_MATERIAL);

        topPageMaterial = new PhongMaterial(Color.rgb(248, 243, 230));
        topPageMaterial.setSpecularColor(Color.rgb(60, 58, 52));
        topPageMaterial.setSpecularPower(6.0);
        topPageMaterial.setDiffuseMap(createDefaultPageTexture(leftSide));

        topPageSurface = new MeshView(createSlightlyCrownedPageMesh(pageWidth, pageHeight, leftSide));
        topPageSurface.setMaterial(topPageMaterial);
        topPageSurface.setTranslateY(-BookCover.COVER_THICKNESS - maxStackThickness - 0.04);

        rootGroup.getChildren().addAll(paperStack, topPageSurface);
    }

    public Group getRootGroup() {
        return rootGroup;
    }

    public MeshView getTopPageSurface() {
        return topPageSurface;
    }

    public void setStackRatio(double ratio) {
        double clamped = Math.max(0.08, Math.min(1.0, ratio));
        double h = maxStackThickness * clamped;
        paperStack.setScaleY(clamped);
        paperStack.setTranslateY(-BookCover.COVER_THICKNESS - h / 2.0);
        topPageSurface.setTranslateY(-BookCover.COVER_THICKNESS - h - 0.04);
    }

    public void setPageImage(Image image) {
        if (image != null) {
            topPageMaterial.setDiffuseMap(image);
        }
    }

    public void setVisible(boolean visible) {
        rootGroup.setVisible(visible);
    }

    private TriangleMesh createSlightlyCrownedPageMesh(double width, double height, boolean leftSide) {
        int cols = 12;
        int rows = 8;
        TriangleMesh mesh = new TriangleMesh();

        float[] points = new float[(cols + 1) * (rows + 1) * 3];
        float[] texCoords = new float[(cols + 1) * (rows + 1) * 2];

        int pIdx = 0;
        int tIdx = 0;
        for (int r = 0; r <= rows; r++) {
            double v = (double) r / rows;
            float z = (float) ((0.5 - v) * height); // v=0 top (+Z), v=1 bottom (-Z)
            for (int c = 0; c <= cols; c++) {
                double u = (double) c / cols;
                float x = (float) (leftSide ? -(1.0 - u) * width : u * width);
                // Natural gutter arch near the center spine (u close to 0 on right, u close to 1 on left)
                double spineParam = leftSide ? (1.0 - u) : u;
                float archY = (float) (-Math.sin(spineParam * Math.PI) * 0.42);

                points[pIdx++] = x;
                points[pIdx++] = archY;
                points[pIdx++] = z;

                texCoords[tIdx++] = (float) u;
                texCoords[tIdx++] = (float) v;
            }
        }

        int[] faces = new int[cols * rows * 2 * 6];
        int fIdx = 0;
        int stride = cols + 1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int tl = r * stride + c;
                int tr = tl + 1;
                int bl = tl + stride;
                int br = bl + 1;

                faces[fIdx++] = tl;
                faces[fIdx++] = tl;
                faces[fIdx++] = bl;
                faces[fIdx++] = bl;
                faces[fIdx++] = tr;
                faces[fIdx++] = tr;

                faces[fIdx++] = tr;
                faces[fIdx++] = tr;
                faces[fIdx++] = bl;
                faces[fIdx++] = bl;
                faces[fIdx++] = br;
                faces[fIdx++] = br;
            }
        }

        mesh.getPoints().setAll(points);
        mesh.getTexCoords().setAll(texCoords);
        mesh.getFaces().setAll(faces);
        return mesh;
    }

    private static PhongMaterial createLayeredPaperEdgeMaterial() {
        int w = 32;
        int h = 64;
        WritableImage img = new WritableImage(w, h);
        PixelWriter writer = img.getPixelWriter();
        Color cream = Color.rgb(242, 235, 218);
        Color sheetLine = Color.rgb(208, 198, 178);

        for (int y = 0; y < h; y++) {
            Color rowColor = (y % 3 == 0) ? sheetLine : cream;
            for (int x = 0; x < w; x++) {
                writer.setColor(x, y, rowColor);
            }
        }

        PhongMaterial mat = new PhongMaterial();
        mat.setDiffuseMap(img);
        mat.setSpecularColor(Color.rgb(45, 45, 40));
        mat.setSpecularPower(6.0);
        return mat;
    }

    private static Image createDefaultPageTexture(boolean leftSide) {
        int w = 256;
        int h = 340;
        WritableImage img = new WritableImage(w, h);
        PixelWriter writer = img.getPixelWriter();
        Color paper = Color.rgb(249, 244, 232);
        Color gutterShadow = Color.rgb(224, 216, 198);
        Color inkLine = Color.rgb(92, 86, 78);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double distFromSpine = leftSide ? (w - 1 - x) : x;
                double shade = Math.min(1.0, distFromSpine / 26.0);
                Color base = gutterShadow.interpolate(paper, shade);

                boolean marginBox = x > 26 && x < w - 26 && y > 34 && y < h - 30;
                boolean isTextRow = marginBox && ((y - 34) % 14 < 3) && (y > 60 || x < w - 65);
                writer.setColor(x, y, isTextRow ? base.interpolate(inkLine, 0.55) : base);
            }
        }
        return img;
    }
}
