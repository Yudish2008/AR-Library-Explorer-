package com.arlibrary.books;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SubScene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.transform.Rotate;

import java.util.function.Consumer;

/**
 * Handles 3D mouse hover/click ray-picking, proximity selection (key E),
 * and building/attaching the carried 3D closed book prop between the boy's
 * hands and reading tables.
 */
public final class BookInteraction {

    public static final double INTERACTION_RANGE = 115.0;
    public static final double TABLE_INTERACTION_RANGE = 180.0;

    private final BookManager bookManager;
    private Consumer<Book> onBookSelected;
    private Group activePropGroup;

    public BookInteraction(BookManager bookManager) {
        this.bookManager = bookManager;
    }

    public void setOnBookSelected(Consumer<Book> onBookSelected) {
        this.onBookSelected = onBookSelected;
    }

    public void attachToSubScene(SubScene subScene) {
        subScene.addEventHandler(MouseEvent.MOUSE_MOVED, event -> {
            Book hit = pickBook(event.getPickResult());
            bookManager.setHoveredBook(hit);
        });

        subScene.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() != MouseButton.PRIMARY || !event.isStillSincePress()) {
                return;
            }
            Book hit = pickBook(event.getPickResult());
            if (hit != null && !hit.isPickedUp()) {
                select(hit);
            }
        });
    }

    public Book selectNearestBook(double boyX, double boyZ) {
        Book nearest = bookManager.findNearestBook(boyX, boyZ, INTERACTION_RANGE);
        if (nearest != null) {
            select(nearest);
        }
        return nearest;
    }

    public boolean isWithinPickupRange(Book book, double boyX, double boyZ) {
        return book != null && !book.isPickedUp()
                && bookManager.distanceToBook(book, boyX, boyZ) <= INTERACTION_RANGE;
    }

    /**
     * Marks {@code book} as picked up from its shelf and attaches a 3D closed hardcover
     * volume to {@code carryAnchor}.
     */
    public boolean attachBookToCarryAnchor(Book book, Group carryAnchor) {
        if (book == null || carryAnchor == null || bookManager.getCarriedBook() != null) {
            return false;
        }
        detachProp();
        book.setPickedUp(true);
        bookManager.clearSelection();
        bookManager.setCarriedBook(book);

        Group prop = createClosedBookProp(book);
        // Tilt flat slightly in hands so cover and page block are clearly visible
        prop.getTransforms().add(new Rotate(62, Rotate.X_AXIS));
        carryAnchor.getChildren().add(prop);
        activePropGroup = prop;
        return true;
    }

    /**
     * Transfers the currently carried book from {@code carryAnchor} onto {@code tableAnchor}.
     */
    public boolean placeCarriedBookOnTable(Group carryAnchor, Group tableAnchor) {
        Book carried = bookManager.getCarriedBook();
        if (carried == null || carryAnchor == null || tableAnchor == null) {
            return false;
        }
        detachProp();
        carryAnchor.getChildren().clear();

        Group prop = createClosedBookProp(carried);
        // Lay flat on tabletop (book thickness ~8 cm -> half thickness above Y=0)
        prop.getTransforms().add(new Rotate(90, Rotate.X_AXIS));
        prop.setTranslateY(-3.5);
        tableAnchor.getChildren().clear();
        tableAnchor.getChildren().add(prop);
        activePropGroup = prop;

        bookManager.setCarriedBook(null);
        bookManager.setTableBook(carried);
        return true;
    }

    /**
     * Returns the currently carried book back to its original bookshelf slot.
     */
    public boolean returnCarriedBookToShelf(Group carryAnchor) {
        Book carried = bookManager.getCarriedBook();
        if (carried == null) {
            return false;
        }
        detachProp();
        if (carryAnchor != null) {
            carryAnchor.getChildren().clear();
        }
        carried.setPickedUp(false);
        bookManager.setCarriedBook(null);
        return true;
    }

    public Group getActivePropGroup() {
        return activePropGroup;
    }

    public Group createClosedBookProp(Book book) {
        Group prop = new Group();
        double width = 22.0;
        double height = 28.0;
        double thickness = Math.max(5.5, Math.min(8.5, book.getThickness() * 0.75));

        PhongMaterial coverMat = new PhongMaterial(book.getCoverColor());
        coverMat.setSpecularColor(Color.rgb(210, 190, 145));
        coverMat.setSpecularPower(26.0);

        PhongMaterial pagesMat = new PhongMaterial(Color.rgb(242, 236, 220));
        pagesMat.setSpecularColor(Color.rgb(50, 50, 45));
        pagesMat.setSpecularPower(6.0);

        Box frontBoard = new Box(width, height, 1.4);
        frontBoard.setTranslateZ(thickness / 2.0 - 0.7);
        frontBoard.setMaterial(coverMat);

        Box backBoard = new Box(width, height, 1.4);
        backBoard.setTranslateZ(-thickness / 2.0 + 0.7);
        backBoard.setMaterial(coverMat);

        Box spine = new Box(1.8, height, thickness);
        spine.setTranslateX(-width / 2.0 + 0.9);
        spine.setMaterial(coverMat);

        Box pageBlock = new Box(width - 2.2, height - 2.2, thickness - 2.6);
        pageBlock.setTranslateX(0.6);
        pageBlock.setMaterial(pagesMat);

        prop.getChildren().addAll(frontBoard, backBoard, spine, pageBlock);
        return prop;
    }

    private void detachProp() {
        if (activePropGroup != null && activePropGroup.getParent() instanceof Group parent) {
            parent.getChildren().remove(activePropGroup);
        }
        activePropGroup = null;
    }

    private void select(Book book) {
        bookManager.selectBook(book);
        if (onBookSelected != null) {
            onBookSelected.accept(book);
        }
    }

    private Book pickBook(PickResult pickResult) {
        if (pickResult == null) {
            return null;
        }
        Node node = pickResult.getIntersectedNode();
        return bookManager.findBookByNode(node);
    }
}
