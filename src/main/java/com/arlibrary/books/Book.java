package com.arlibrary.books;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;

/**
 * Represents an individual selectable 3D book in the library catalog,
 * storing bibliographic metadata, cover design, page count, and its 3D shelf placement.
 */
public final class Book {

    private final String id;
    private final String title;
    private final String author;
    private final String category;
    private final String description;
    private final String coverDesign;
    private final int pageCount;
    private final Color coverColor;
    private final int paletteIndex;

    private final double thickness;
    private final double height;
    private final double depth;

    private Box shelfMesh;
    private PhongMaterial defaultMaterial;
    private Group homeShelfGroup;
    private double homeX;
    private double homeY;
    private double homeZ;
    private boolean pickedUp = false;

    public Book(
            String id,
            String title,
            String author,
            String category,
            String description,
            String coverDesign,
            int pageCount,
            Color coverColor,
            int paletteIndex,
            double thickness,
            double height,
            double depth
    ) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
        this.description = description;
        this.coverDesign = coverDesign;
        this.pageCount = pageCount;
        this.coverColor = coverColor;
        this.paletteIndex = paletteIndex;
        this.thickness = thickness;
        this.height = height;
        this.depth = depth;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getCoverDesign() {
        return coverDesign;
    }

    public int getPageCount() {
        return pageCount;
    }

    public Color getCoverColor() {
        return coverColor;
    }

    public int getPaletteIndex() {
        return paletteIndex;
    }

    public double getThickness() {
        return thickness;
    }

    public double getHeight() {
        return height;
    }

    public double getDepth() {
        return depth;
    }

    public Box getShelfMesh() {
        return shelfMesh;
    }

    public void bindShelfMesh(
            Box mesh,
            PhongMaterial defaultMaterial,
            Group homeShelfGroup,
            double homeX,
            double homeY,
            double homeZ
    ) {
        this.shelfMesh = mesh;
        this.defaultMaterial = defaultMaterial;
        this.homeShelfGroup = homeShelfGroup;
        this.homeX = homeX;
        this.homeY = homeY;
        this.homeZ = homeZ;
    }

    public PhongMaterial getDefaultMaterial() {
        return defaultMaterial;
    }

    public Group getHomeShelfGroup() {
        return homeShelfGroup;
    }

    public double getHomeX() {
        return homeX;
    }

    public double getHomeY() {
        return homeY;
    }

    public double getHomeZ() {
        return homeZ;
    }

    public boolean isPickedUp() {
        return pickedUp;
    }

    public void setPickedUp(boolean pickedUp) {
        this.pickedUp = pickedUp;
        if (shelfMesh != null) {
            shelfMesh.setVisible(!pickedUp);
        }
    }

    public Point3D getWorldPosition() {
        if (shelfMesh == null || homeShelfGroup == null) {
            return Point3D.ZERO;
        }
        return shelfMesh.localToScene(0, 0, 0);
    }
}
