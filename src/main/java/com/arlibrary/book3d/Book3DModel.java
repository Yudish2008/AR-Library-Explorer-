package com.arlibrary.book3d;

import com.arlibrary.books.Book;
import com.arlibrary.pageengine.PageMesh;
import com.arlibrary.pageengine.PageTurnController;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/**
 * Complete articulated 3D hardcover book model resting naturally on a reading table.
 * Combines front/back {@link BookCover}s, ribbed {@link BookSpine}, left/right
 * {@link BookPage} paper stacks, and the live {@link PageMesh}/{@link PageTurnController}
 * for realistic 3D page-turning animations.
 */
public final class Book3DModel {

    public static final double PAGE_WIDTH = 17.5;
    public static final double PAGE_HEIGHT = 24.5;
    public static final double COVER_OVERHANG = 1.0;
    public static final double COVER_WIDTH = PAGE_WIDTH + COVER_OVERHANG;
    public static final double COVER_HEIGHT = PAGE_HEIGHT + COVER_OVERHANG * 2.0;
    public static final double SPINE_WIDTH = 2.6;
    public static final double MAX_SIDE_STACK_THICKNESS = 1.45;

    private final Book book;
    private final Group rootGroup = new Group();
    private final Group activePageAnchor = new Group();

    private final BookCover backCover;
    private final BookCover frontCover;
    private final BookSpine spine;
    private final BookPage leftPage;
    private final BookPage rightPage;

    private final PageMesh turningPageMesh;
    private final PageTurnController pageTurnController;

    private double openProgress = 0.0;
    private double targetOpenProgress = 0.0;

    public Book3DModel(Book book) {
        this.book = book;
        Color coverColor = (book != null) ? book.getCoverColor() : Color.rgb(126, 46, 42);

        this.backCover = new BookCover(COVER_WIDTH, COVER_HEIGHT, coverColor, false);
        this.frontCover = new BookCover(COVER_WIDTH, COVER_HEIGHT, coverColor, true);
        this.spine = new BookSpine(SPINE_WIDTH, COVER_HEIGHT, BookCover.COVER_THICKNESS + 0.3, coverColor);

        this.leftPage = new BookPage(PAGE_WIDTH, PAGE_HEIGHT, MAX_SIDE_STACK_THICKNESS, true);
        this.rightPage = new BookPage(PAGE_WIDTH, PAGE_HEIGHT, MAX_SIDE_STACK_THICKNESS, false);

        this.turningPageMesh = new PageMesh(PAGE_WIDTH, PAGE_HEIGHT);
        this.pageTurnController = new PageTurnController(turningPageMesh);

        backCover.getHingeGroup().setTranslateX(SPINE_WIDTH * 0.25);
        frontCover.getHingeGroup().setTranslateX(SPINE_WIDTH * 0.25);
        leftPage.getRootGroup().setTranslateX(-SPINE_WIDTH * 0.25);
        rightPage.getRootGroup().setTranslateX(SPINE_WIDTH * 0.25);
        activePageAnchor.setTranslateX(SPINE_WIDTH * 0.25);
        activePageAnchor.setTranslateY(-BookCover.COVER_THICKNESS - MAX_SIDE_STACK_THICKNESS - 0.08);
        activePageAnchor.getChildren().add(turningPageMesh.getRootGroup());

        rootGroup.getChildren().addAll(
                spine.getRootGroup(),
                backCover.getHingeGroup(),
                frontCover.getHingeGroup(),
                leftPage.getRootGroup(),
                rightPage.getRootGroup(),
                activePageAnchor
        );

        setOpenProgressImmediate(0.0);
    }

    public Book getBook() {
        return book;
    }

    public Group getRootGroup() {
        return rootGroup;
    }

    public Group getActivePageAnchor() {
        return activePageAnchor;
    }

    public BookPage getLeftPage() {
        return leftPage;
    }

    public BookPage getRightPage() {
        return rightPage;
    }

    public BookCover getFrontCover() {
        return frontCover;
    }

    public BookCover getBackCover() {
        return backCover;
    }

    public PageMesh getTurningPageMesh() {
        return turningPageMesh;
    }

    public PageTurnController getPageTurnController() {
        return pageTurnController;
    }

    public double getOpenProgress() {
        return openProgress;
    }

    public boolean isFullyOpen() {
        return openProgress >= 0.99;
    }

    public void setTargetOpenProgress(double target) {
        this.targetOpenProgress = Math.max(0.0, Math.min(1.0, target));
    }

    public void setOpenProgressImmediate(double progress) {
        this.openProgress = Math.max(0.0, Math.min(1.0, progress));
        this.targetOpenProgress = this.openProgress;
        applyOpenPose();
    }

    public void update(double deltaSeconds) {
        if (Math.abs(targetOpenProgress - openProgress) > 1e-4) {
            double speed = 1.45;
            double delta = Math.signum(targetOpenProgress - openProgress) * speed * deltaSeconds;
            if (Math.abs(delta) >= Math.abs(targetOpenProgress - openProgress)) {
                openProgress = targetOpenProgress;
            } else {
                openProgress += delta;
            }
            applyOpenPose();
        }
    }

    public void updateReadingSpreadImages(Image leftImage, Image rightImage, double progressFraction) {
        leftPage.setPageImage(leftImage);
        rightPage.setPageImage(rightImage);
        double clamped = Math.max(0.15, Math.min(0.85, progressFraction));
        if (isFullyOpen()) {
            leftPage.setStackRatio(clamped);
            rightPage.setStackRatio(1.0 - clamped + 0.15);
            activePageAnchor.setTranslateY(-BookCover.COVER_THICKNESS - MAX_SIDE_STACK_THICKNESS * (1.0 - clamped + 0.15) - 0.08);
        }
    }

    private void applyOpenPose() {
        double t = openProgress * openProgress * (3.0 - 2.0 * openProgress);

        frontCover.setHingeAngle(-180.0 * t);

        double closedCoverTopY = -BookCover.COVER_THICKNESS - MAX_SIDE_STACK_THICKNESS * 1.1;
        frontCover.setOffsetY(closedCoverTopY * (1.0 - t));

        boolean showLeftPages = t > 0.30;
        leftPage.setVisible(showLeftPages);
        if (showLeftPages) {
            double leftRatio = Math.min(0.65, 0.25 + 0.40 * ((t - 0.30) / 0.70));
            leftPage.setStackRatio(leftRatio);
        }

        double rightRatio = 1.0 - 0.35 * t;
        rightPage.setStackRatio(rightRatio);
    }
}
