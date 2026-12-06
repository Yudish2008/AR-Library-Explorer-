package com.arlibrary.books;

import com.arlibrary.utils.AssetManager;
import javafx.scene.Group;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.transform.Rotate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.IntFunction;

/**
 * Builds an interactive 3D mahogany bookshelf unit with 5 shelf tiers
 * populated with individually selectable {@link Book} meshes.
 */
public final class BookShelf {

    public static final double SHELF_WIDTH = 220.0;
    public static final double SHELF_HEIGHT = 250.0;
    public static final double SHELF_DEPTH = 48.0;

    private static final double[] TIER_Y = {-16, -62, -108, -154, -200};

    private final String label;
    private final double worldX;
    private final double worldZ;
    private final double rotationY;
    private final Group rootGroup = new Group();
    private final List<Book> books = new ArrayList<>();

    public BookShelf(
            String label,
            double worldX,
            double worldZ,
            double rotationY,
            AssetManager assetManager,
            Random random,
            IntFunction<Book> bookSupplier
    ) {
        this.label = label;
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.rotationY = rotationY;

        rootGroup.setTranslateX(worldX);
        rootGroup.setTranslateZ(worldZ);
        rootGroup.getTransforms().add(new Rotate(rotationY, Rotate.Y_AXIS));

        buildStructure(assetManager, random, bookSupplier);
    }

    public String getLabel() {
        return label;
    }

    public double getWorldX() {
        return worldX;
    }

    public double getWorldZ() {
        return worldZ;
    }

    public double getRotationY() {
        return rotationY;
    }

    public Group getRootGroup() {
        return rootGroup;
    }

    public List<Book> getBooks() {
        return Collections.unmodifiableList(books);
    }

    private void buildStructure(AssetManager assetManager, Random random, IntFunction<Book> bookSupplier) {
        PhongMaterial mahogany = assetManager.getMahoganyMaterial();

        Box backPanel = new Box(SHELF_WIDTH, SHELF_HEIGHT, 6);
        backPanel.setTranslateY(-SHELF_HEIGHT / 2.0);
        backPanel.setTranslateZ(-SHELF_DEPTH / 2.0 + 3);
        backPanel.setMaterial(mahogany);

        Box leftSide = new Box(10, SHELF_HEIGHT, SHELF_DEPTH);
        leftSide.setTranslateX(-SHELF_WIDTH / 2.0 + 5);
        leftSide.setTranslateY(-SHELF_HEIGHT / 2.0);
        leftSide.setMaterial(mahogany);

        Box rightSide = new Box(10, SHELF_HEIGHT, SHELF_DEPTH);
        rightSide.setTranslateX(SHELF_WIDTH / 2.0 - 5);
        rightSide.setTranslateY(-SHELF_HEIGHT / 2.0);
        rightSide.setMaterial(mahogany);

        Box crown = new Box(SHELF_WIDTH + 10, 12, SHELF_DEPTH + 8);
        crown.setTranslateY(-SHELF_HEIGHT + 6);
        crown.setMaterial(mahogany);

        Box plinth = new Box(SHELF_WIDTH + 4, 14, SHELF_DEPTH + 4);
        plinth.setTranslateY(-7);
        plinth.setMaterial(mahogany);

        rootGroup.getChildren().addAll(backPanel, leftSide, rightSide, crown, plinth);

        for (double boardY : TIER_Y) {
            Box board = new Box(SHELF_WIDTH - 16, 6, SHELF_DEPTH - 4);
            board.setTranslateY(boardY);
            board.setMaterial(mahogany);
            rootGroup.getChildren().add(board);

            populateTier(boardY - 3, SHELF_WIDTH - 28, assetManager, random, bookSupplier);
        }
    }

    private void populateTier(
            double shelfSurfaceY,
            double usableWidth,
            AssetManager assetManager,
            Random random,
            IntFunction<Book> bookSupplier
    ) {
        double cursorX = -usableWidth / 2.0;
        double endX = usableWidth / 2.0 - 6;

        while (cursorX < endX) {
            Book book = bookSupplier.apply(books.size());
            if (cursorX + book.getThickness() > endX) {
                break;
            }

            Box mesh = new Box(book.getThickness(), book.getHeight(), book.getDepth());
            double posX = cursorX + book.getThickness() / 2.0;
            double posY = shelfSurfaceY - book.getHeight() / 2.0;
            double posZ = 4.0 + random.nextDouble() * 4.0;

            mesh.setTranslateX(posX);
            mesh.setTranslateY(posY);
            mesh.setTranslateZ(posZ);

            PhongMaterial mat = assetManager.getBookSpineMaterial(book.getPaletteIndex());
            mesh.setMaterial(mat);
            mesh.setUserData(book);

            book.bindShelfMesh(mesh, mat, rootGroup, posX, posY, posZ);
            rootGroup.getChildren().add(mesh);
            books.add(book);

            cursorX += book.getThickness() + 1.2 + (random.nextDouble() < 0.08 ? 8.0 : 0.0);
        }
    }
}
