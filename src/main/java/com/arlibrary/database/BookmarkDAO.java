package com.arlibrary.database;

import com.arlibrary.reading.BookmarkManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for persisting and retrieving page bookmarks in SQLite.
 */
public final class BookmarkDAO {

    private final DatabaseConnection dbConnection;

    public BookmarkDAO(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    public void saveBookmark(BookmarkManager.BookmarkEntry entry) throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO bookmarks (book_id, page_number, label, created_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(book_id, page_number) DO UPDATE SET
                    label = excluded.label,
                    created_at = excluded.created_at
                """)) {
            ps.setString(1, entry.bookId());
            ps.setInt(2, entry.pageNumber());
            ps.setString(3, entry.label());
            ps.setString(4, entry.createdAt());
            ps.executeUpdate();
        }
    }

    public void deleteBookmark(String bookId, int pageNumber) throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM bookmarks WHERE book_id = ? AND page_number = ?")) {
            ps.setString(1, bookId);
            ps.setInt(2, pageNumber);
            ps.executeUpdate();
        }
    }

    public List<BookmarkManager.BookmarkEntry> findByBookId(String bookId) throws SQLException {
        Connection conn = dbConnection.getConnection();
        List<BookmarkManager.BookmarkEntry> results = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT book_id, page_number, label, created_at
                FROM bookmarks
                WHERE book_id = ?
                ORDER BY page_number ASC
                """)) {
            ps.setString(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new BookmarkManager.BookmarkEntry(
                            rs.getString("book_id"),
                            rs.getInt("page_number"),
                            rs.getString("label"),
                            rs.getString("created_at")
                    ));
                }
            }
        }
        return results;
    }
}
