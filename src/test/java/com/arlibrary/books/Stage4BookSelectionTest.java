package com.arlibrary.books;

import com.arlibrary.scene.LibraryEnvironment;
import com.arlibrary.scene.LightingManager;
import com.arlibrary.utils.AssetManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 4 tests for cataloged book metadata, shelf node lookup,
 * proximity selection, and 3D highlight state transitions.
 */
class Stage4BookSelectionTest {

    @Test
    void allShelfBooksHaveMetadataAndMeshLookup() {
        AssetManager assets = new AssetManager();
        BookManager manager = new BookManager();
        new LibraryEnvironment(assets, new LightingManager(assets), manager);

        assertEquals(9, manager.getShelves().size());
        assertTrue(manager.getAllBooks().size() >= 450);

        Book first = manager.getAllBooks().get(0);
        assertNotNull(first.getTitle());
        assertFalse(first.getAuthor().isBlank());
        assertFalse(first.getCategory().isBlank());
        assertFalse(first.getDescription().isBlank());
        assertFalse(first.getCoverDesign().isBlank());
        assertTrue(first.getPageCount() >= 12);
        assertSame(first, manager.findBookByNode(first.getShelfMesh()));
    }

    @Test
    void proximitySelectionAndHighlightWorkNearShelf() {
        AssetManager assets = new AssetManager();
        BookManager manager = new BookManager();
        new LibraryEnvironment(assets, new LightingManager(assets), manager);

        BookInteraction interaction = new BookInteraction(manager);
        // Stand just in front of Shelf-W2 at (-560, 0) facing +X -> boy at (-490, 0)
        Book selected = interaction.selectNearestBook(-490.0, 0.0);
        assertNotNull(selected, "Boy standing beside Shelf-W2 should find a nearby book");
        assertSame(selected, manager.getSelectedBook());
        assertTrue(interaction.isWithinPickupRange(selected, -490.0, 0.0));
        assertNotEquals(selected.getDefaultMaterial(), selected.getShelfMesh().getMaterial(),
                "Selected book must use highlight material");
        assertTrue(selected.getShelfMesh().getTranslateZ() > selected.getHomeZ(),
                "Selected book should slide slightly forward on the shelf");

        manager.clearSelection();
        assertSame(selected.getDefaultMaterial(), selected.getShelfMesh().getMaterial());
        assertEquals(selected.getHomeZ(), selected.getShelfMesh().getTranslateZ(), 0.001);
    }
}
