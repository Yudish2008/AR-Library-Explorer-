package com.arlibrary.reading;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages reading bookmarks per book (add, toggle, list, and lookup).
 */
public final class BookmarkManager {

    public record BookmarkEntry(String bookId, int pageNumber, String label, String createdAt) {
        @Override
        public String toString() {
            return "Page " + pageNumber + " — " + label;
        }
    }

    private final Map<String, Map<Integer, BookmarkEntry>> bookmarksByBook = new LinkedHashMap<>();

    public boolean isBookmarked(String bookId, int pageNumber) {
        if (bookId == null) {
            return false;
        }
        Map<Integer, BookmarkEntry> bookMarks = bookmarksByBook.get(bookId);
        return bookMarks != null && bookMarks.containsKey(pageNumber);
    }

    public boolean toggleBookmark(String bookId, int pageNumber, String label) {
        if (bookId == null || pageNumber <= 0) {
            return false;
        }
        Map<Integer, BookmarkEntry> bookMarks =
                bookmarksByBook.computeIfAbsent(bookId, k -> new LinkedHashMap<>());
        if (bookMarks.containsKey(pageNumber)) {
            bookMarks.remove(pageNumber);
            return false;
        }
        String safeLabel = (label != null && !label.isBlank()) ? label : ("Page " + pageNumber);
        bookMarks.put(pageNumber, new BookmarkEntry(bookId, pageNumber, safeLabel, Instant.now().toString()));
        return true;
    }

    public void putBookmark(BookmarkEntry entry) {
        if (entry == null || entry.bookId() == null) {
            return;
        }
        bookmarksByBook
                .computeIfAbsent(entry.bookId(), k -> new LinkedHashMap<>())
                .put(entry.pageNumber(), entry);
    }

    public void removeBookmark(String bookId, int pageNumber) {
        Map<Integer, BookmarkEntry> bookMarks = bookmarksByBook.get(bookId);
        if (bookMarks != null) {
            bookMarks.remove(pageNumber);
        }
    }

    public List<BookmarkEntry> getBookmarks(String bookId) {
        Map<Integer, BookmarkEntry> bookMarks = bookmarksByBook.get(bookId);
        if (bookMarks == null || bookMarks.isEmpty()) {
            return Collections.emptyList();
        }
        List<BookmarkEntry> list = new ArrayList<>(bookMarks.values());
        list.sort((a, b) -> Integer.compare(a.pageNumber(), b.pageNumber()));
        return list;
    }
}
