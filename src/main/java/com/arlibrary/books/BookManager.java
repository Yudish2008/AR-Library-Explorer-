package com.arlibrary.books;

import javafx.scene.Node;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Manages the full library book catalog, shelf registrations, proximity lookup,
 * carried/placed state, and 3D highlight state for hovered and selected books.
 */
public final class BookManager {

    private static final String[] CATEGORIES = {
            "Literature", "Physics", "Astronomy", "History",
            "Architecture", "Mathematics", "Natural Science", "Philosophy"
    };

    private static final String[] FEATURED_TITLES = {
            "The Architecture of Quiet Light",
            "Celestial Cartography & Star Lore",
            "Principia of Motion and Form",
            "Chronicles of the Grand Reading Hall",
            "Foundations of Pure Geometry",
            "Botanical Atlases of the Old World",
            "Essays on Curiosity and Reason",
            "Voyages Across Meridian Seas",
            "Harmony of Timber and Stone",
            "Letters to a Young Naturalist"
    };

    private static final String[] AUTHORS = {
            "Dr. Clara Vance", "Arthur Pendelton", "Prof. Julian Thorne",
            "Eleanor Ashford", "Marcus Halstead", "Dr. Helena Rook",
            "Samuel Whitmore", "Beatrice Sterling", "Prof. Owen Mercer", "Linnea Lindqvist"
    };

    private static final String[] COVER_DESIGNS = {
            "Gold-foil embossed spine",
            "Clothbound linen hardcover",
            "Tooled leather archival edition",
            "Marbled endpaper classic",
            "Gilt-edged collector volume"
    };

    private static final Color[] PALETTE_COLORS = {
            Color.rgb(138, 42, 40),
            Color.rgb(38, 72, 114),
            Color.rgb(42, 94, 62),
            Color.rgb(162, 110, 44),
            Color.rgb(92, 54, 40),
            Color.rgb(104, 52, 96),
            Color.rgb(58, 92, 98),
            Color.rgb(154, 72, 48),
            Color.rgb(66, 68, 76),
            Color.rgb(184, 146, 78)
    };

    private final List<BookShelf> shelves = new ArrayList<>();
    private final List<Book> allBooks = new ArrayList<>();
    private final Map<Node, Book> meshToBook = new IdentityHashMap<>();
    private final Map<Book, BookShelf> bookToShelf = new IdentityHashMap<>();

    private final PhongMaterial hoverMaterial;
    private final PhongMaterial selectedMaterial;

    private Book hoveredBook;
    private Book selectedBook;
    private Book carriedBook;
    private Book tableBook;
    private int sequenceCounter = 0;

    public BookManager() {
        this.hoverMaterial = createHighlightMaterial(Color.rgb(245, 204, 108), Color.rgb(120, 88, 22));
        this.selectedMaterial = createHighlightMaterial(Color.rgb(255, 222, 112), Color.rgb(190, 140, 26));
    }

    public Book createCatalogBook(Random random) {
        int idx = sequenceCounter++;
        String id = String.format("BK-%04d", idx + 1);
        int paletteIdx = random.nextInt(PALETTE_COLORS.length);

        String title;
        if (idx < FEATURED_TITLES.length) {
            title = FEATURED_TITLES[idx];
        } else {
            String base = FEATURED_TITLES[idx % FEATURED_TITLES.length];
            int volume = (idx / FEATURED_TITLES.length) + 1;
            title = base + " (Vol. " + volume + ")";
        }

        String author = AUTHORS[idx % AUTHORS.length];
        String category = CATEGORIES[idx % CATEGORIES.length];
        String coverDesign = COVER_DESIGNS[idx % COVER_DESIGNS.length];
        int pageCount = 12 + (idx % 9) * 4;

        String description = String.format(
                "An illustrated %s volume by %s (%s). Explores key principles, historical plates, and annotated chapters.",
                category.toLowerCase(),
                author,
                coverDesign.toLowerCase()
        );

        double thickness = 7.0 + random.nextDouble() * 5.0;
        double height = 28.0 + random.nextDouble() * 10.0;
        double depth = 24.0 + random.nextDouble() * 6.0;

        return new Book(
                id,
                title,
                author,
                category,
                description,
                coverDesign,
                pageCount,
                PALETTE_COLORS[paletteIdx],
                paletteIdx,
                thickness,
                height,
                depth
        );
    }

    public void registerShelf(BookShelf shelf) {
        shelves.add(shelf);
        for (Book book : shelf.getBooks()) {
            allBooks.add(book);
            bookToShelf.put(book, shelf);
            if (book.getShelfMesh() != null) {
                meshToBook.put(book.getShelfMesh(), book);
            }
        }
    }

    public List<BookShelf> getShelves() {
        return Collections.unmodifiableList(shelves);
    }

    public List<Book> getAllBooks() {
        return Collections.unmodifiableList(allBooks);
    }

    public Book findBookByNode(Node node) {
        return (node == null) ? null : meshToBook.get(node);
    }

    public Book getHoveredBook() {
        return hoveredBook;
    }

    public Book getSelectedBook() {
        return selectedBook;
    }

    public Book getCarriedBook() {
        return carriedBook;
    }

    public void setCarriedBook(Book carriedBook) {
        this.carriedBook = carriedBook;
    }

    public Book getTableBook() {
        return tableBook;
    }

    public void setTableBook(Book tableBook) {
        this.tableBook = tableBook;
    }

    public void setHoveredBook(Book book) {
        if (hoveredBook == book) {
            return;
        }
        Book previous = hoveredBook;
        hoveredBook = book;
        refreshVisual(previous);
        refreshVisual(hoveredBook);
    }

    public void selectBook(Book book) {
        if (selectedBook == book) {
            return;
        }
        Book previous = selectedBook;
        selectedBook = book;
        refreshVisual(previous);
        refreshVisual(selectedBook);
    }

    public void clearSelection() {
        selectBook(null);
    }

    public Book findNearestBook(double worldX, double worldZ, double maxDistance) {
        Book bestBook = null;
        double bestDistSq = maxDistance * maxDistance;

        for (Book book : allBooks) {
            if (book.isPickedUp()) {
                continue;
            }
            double[] pos = computeWorldXZ(book);
            double dx = pos[0] - worldX;
            double dz = pos[1] - worldZ;
            double distSq = dx * dx + dz * dz;
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                bestBook = book;
            }
        }
        return bestBook;
    }

    public double distanceToBook(Book book, double worldX, double worldZ) {
        if (book == null) {
            return Double.POSITIVE_INFINITY;
        }
        double[] pos = computeWorldXZ(book);
        return Math.hypot(pos[0] - worldX, pos[1] - worldZ);
    }

    public double[] computeWorldXZ(Book book) {
        BookShelf shelf = bookToShelf.get(book);
        if (shelf == null) {
            return new double[]{0.0, 0.0};
        }
        double rad = Math.toRadians(shelf.getRotationY());
        double localX = book.getHomeX();
        double localZ = book.getHomeZ();
        double wx = shelf.getWorldX() + localX * Math.cos(rad) + localZ * Math.sin(rad);
        double wz = shelf.getWorldZ() - localX * Math.sin(rad) + localZ * Math.cos(rad);
        return new double[]{wx, wz};
    }

    private void refreshVisual(Book book) {
        if (book == null || book.getShelfMesh() == null) {
            return;
        }
        Box mesh = book.getShelfMesh();
        if (book == selectedBook && !book.isPickedUp()) {
            mesh.setMaterial(selectedMaterial);
            mesh.setTranslateZ(book.getHomeZ() + 7.5);
        } else if (book == hoveredBook && !book.isPickedUp()) {
            mesh.setMaterial(hoverMaterial);
            mesh.setTranslateZ(book.getHomeZ() + 3.5);
        } else {
            mesh.setMaterial(book.getDefaultMaterial());
            mesh.setTranslateZ(book.getHomeZ());
        }
    }

    private static PhongMaterial createHighlightMaterial(Color diffuse, Color selfIllum) {
        PhongMaterial mat = new PhongMaterial(diffuse);
        mat.setSpecularColor(Color.rgb(255, 250, 225));
        mat.setSpecularPower(48.0);

        WritableImage glow = new WritableImage(2, 2);
        PixelWriter writer = glow.getPixelWriter();
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 2; x++) {
                writer.setColor(x, y, selfIllum);
            }
        }
        mat.setSelfIlluminationMap(glow);
        return mat;
    }
}
