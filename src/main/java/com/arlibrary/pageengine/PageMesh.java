package com.arlibrary.pageengine;

import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;

/**
 * Subdivided double-sided 3D page geometry backed by pre-allocated vertex arrays
 * and two synchronized {@link MeshView} surfaces (front face and reverse face)
 * separated by paper thickness so front and reverse page content render cleanly.
 */
public final class PageMesh {

    public static final int DEFAULT_COLS = 28;
    public static final int DEFAULT_ROWS = 20;
    public static final float PAPER_THICKNESS = 0.055f;

    private final int cols;
    private final int rows;
    private final double pageWidth;
    private final double pageHeight;

    private final TriangleMesh frontMesh = new TriangleMesh();
    private final TriangleMesh backMesh = new TriangleMesh();
    private final MeshView frontView;
    private final MeshView backView;
    private final PhongMaterial frontMaterial;
    private final PhongMaterial backMaterial;
    private final Group rootGroup = new Group();

    private final float[] frontPoints;
    private final float[] backPoints;

    public PageMesh(double pageWidth, double pageHeight) {
        this(pageWidth, pageHeight, DEFAULT_COLS, DEFAULT_ROWS);
    }

    public PageMesh(double pageWidth, double pageHeight, int cols, int rows) {
        this.pageWidth = pageWidth;
        this.pageHeight = pageHeight;
        this.cols = cols;
        this.rows = rows;

        int vertexCount = (cols + 1) * (rows + 1);
        this.frontPoints = new float[vertexCount * 3];
        this.backPoints = new float[vertexCount * 3];

        initializeTopology();

        this.frontMaterial = createPaperMaterial();
        this.backMaterial = createPaperMaterial();

        this.frontView = new MeshView(frontMesh);
        this.frontView.setMaterial(frontMaterial);

        this.backView = new MeshView(backMesh);
        this.backView.setMaterial(backMaterial);

        this.rootGroup.getChildren().addAll(frontView, backView);
        this.rootGroup.setVisible(false);
    }

    public int getCols() {
        return cols;
    }

    public int getRows() {
        return rows;
    }

    public double getPageWidth() {
        return pageWidth;
    }

    public double getPageHeight() {
        return pageHeight;
    }

    public Group getRootGroup() {
        return rootGroup;
    }

    public MeshView getFrontView() {
        return frontView;
    }

    public MeshView getBackView() {
        return backView;
    }

    public TriangleMesh getFrontMesh() {
        return frontMesh;
    }

    public TriangleMesh getBackMesh() {
        return backMesh;
    }

    public float[] getFrontPointsBuffer() {
        return frontPoints;
    }

    public float[] getBackPointsBuffer() {
        return backPoints;
    }

    public void setVisible(boolean visible) {
        rootGroup.setVisible(visible);
    }

    public boolean isVisible() {
        return rootGroup.isVisible();
    }

    public void setFrontImage(Image image) {
        if (image != null) {
            frontMaterial.setDiffuseMap(image);
        }
    }

    public void setBackImage(Image image) {
        if (image != null) {
            backMaterial.setDiffuseMap(image);
        }
    }

    /**
     * Pushes updated vertex coordinates from pre-allocated buffers into both JavaFX meshes
     * without allocating new heap arrays.
     */
    public void commitVertices() {
        frontMesh.getPoints().set(0, frontPoints, 0, frontPoints.length);
        backMesh.getPoints().set(0, backPoints, 0, backPoints.length);
    }

    private void initializeTopology() {
        int vertexCount = (cols + 1) * (rows + 1);
        float[] frontTex = new float[vertexCount * 2];
        float[] backTex = new float[vertexCount * 2];

        int pIdx = 0;
        int tIdx = 0;
        for (int r = 0; r <= rows; r++) {
            double v = (double) r / rows;
            float z = (float) ((0.5 - v) * pageHeight);
            for (int c = 0; c <= cols; c++) {
                double u = (double) c / cols;
                float x = (float) (u * pageWidth);

                frontPoints[pIdx] = x;
                frontPoints[pIdx + 1] = 0.0f;
                frontPoints[pIdx + 2] = z;

                backPoints[pIdx] = x;
                backPoints[pIdx + 1] = PAPER_THICKNESS;
                backPoints[pIdx + 2] = z;
                pIdx += 3;

                frontTex[tIdx] = (float) u;
                frontTex[tIdx + 1] = (float) v;

                // Mirror U on the reverse face so text reads left-to-right once turned over
                backTex[tIdx] = (float) (1.0 - u);
                backTex[tIdx + 1] = (float) v;
                tIdx += 2;
            }
        }

        int[] frontFaces = new int[cols * rows * 2 * 6];
        int[] backFaces = new int[cols * rows * 2 * 6];
        int ff = 0;
        int bf = 0;
        int stride = cols + 1;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int tl = r * stride + c;
                int tr = tl + 1;
                int bl = tl + stride;
                int br = bl + 1;

                // Front face: counter-clockwise from -Y (upward)
                frontFaces[ff++] = tl;
                frontFaces[ff++] = tl;
                frontFaces[ff++] = bl;
                frontFaces[ff++] = bl;
                frontFaces[ff++] = tr;
                frontFaces[ff++] = tr;

                frontFaces[ff++] = tr;
                frontFaces[ff++] = tr;
                frontFaces[ff++] = bl;
                frontFaces[ff++] = bl;
                frontFaces[ff++] = br;
                frontFaces[ff++] = br;

                // Reverse face: opposite winding so normal faces +Y when on right, -Y (up) when flipped left
                backFaces[bf++] = tl;
                backFaces[bf++] = tl;
                backFaces[bf++] = tr;
                backFaces[bf++] = tr;
                backFaces[bf++] = bl;
                backFaces[bf++] = bl;

                backFaces[bf++] = tr;
                backFaces[bf++] = tr;
                backFaces[bf++] = br;
                backFaces[bf++] = br;
                backFaces[bf++] = bl;
                backFaces[bf++] = bl;
            }
        }

        frontMesh.getPoints().setAll(frontPoints);
        frontMesh.getTexCoords().setAll(frontTex);
        frontMesh.getFaces().setAll(frontFaces);

        backMesh.getPoints().setAll(backPoints);
        backMesh.getTexCoords().setAll(backTex);
        backMesh.getFaces().setAll(backFaces);
    }

    private static PhongMaterial createPaperMaterial() {
        PhongMaterial mat = new PhongMaterial(Color.rgb(250, 245, 234));
        mat.setSpecularColor(Color.rgb(65, 62, 56));
        mat.setSpecularPower(8.0);
        return mat;
    }
}
