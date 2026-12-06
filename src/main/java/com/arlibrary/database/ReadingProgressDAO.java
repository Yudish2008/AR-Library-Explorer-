package com.arlibrary.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for reading progress and reading session history.
 */
public final class ReadingProgressDAO {

    public record SavedProgress(
            String bookId,
            int currentPage,
            int totalPages,
            double readingSeconds,
            String lastOpenedAt
    ) {
    }

    public record HistoryEntry(
            long id,
            String bookId,
            String openedAt,
            int lastPage,
            double durationSeconds
    ) {
    }

    private final DatabaseConnection dbConnection;

    public ReadingProgressDAO(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    public void saveProgress(String bookId, int currentPage, int totalPages, double readingSeconds)
            throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO reading_progress (book_id, current_page, total_pages, reading_seconds, last_opened_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(book_id) DO UPDATE SET
                    current_page = excluded.current_page,
                    total_pages = excluded.total_pages,
                    reading_seconds = excluded.reading_seconds,
                    last_opened_at = excluded.last_opened_at
                """)) {
            ps.setString(1, bookId);
            ps.setInt(2, currentPage);
            ps.setInt(3, totalPages);
            ps.setDouble(4, readingSeconds);
            ps.setString(5, Instant.now().toString());
            ps.executeUpdate();
        }
    }

    public Optional<SavedProgress> findByBookId(String bookId) throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT book_id, current_page, total_pages, reading_seconds, last_opened_at
                FROM reading_progress
                WHERE book_id = ?
                """)) {
            ps.setString(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new SavedProgress(
                            rs.getString("book_id"),
                            rs.getInt("current_page"),
                            rs.getInt("total_pages"),
                            rs.getDouble("reading_seconds"),
                            rs.getString("last_opened_at")
                    ));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<SavedProgress> findMostRecentProgress() throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT book_id, current_page, total_pages, reading_seconds, last_opened_at
                FROM reading_progress
                ORDER BY last_opened_at DESC
                LIMIT 1
                """);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return Optional.of(new SavedProgress(
                        rs.getString("book_id"),
                        rs.getInt("current_page"),
                        rs.getInt("total_pages"),
                        rs.getDouble("reading_seconds"),
                        rs.getString("last_opened_at")
                ));
            }
        }
        return Optional.empty();
    }

    public void recordHistory(String bookId, int lastPage, double durationSeconds) throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO reading_history (book_id, opened_at, last_page, duration_seconds)
                VALUES (?, ?, ?, ?)
                """)) {
            ps.setString(1, bookId);
            ps.setString(2, Instant.now().toString());
            ps.setInt(3, lastPage);
            ps.setDouble(4, durationSeconds);
            ps.executeUpdate();
        }
    }

    public List<HistoryEntry> listRecentHistory(int limit) throws SQLException {
        Connection conn = dbConnection.getConnection();
        List<HistoryEntry> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT id, book_id, opened_at, last_page, duration_seconds
                FROM reading_history
                ORDER BY id DESC
                LIMIT ?
                """)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new HistoryEntry(
                            rs.getLong("id"),
                            rs.getString("book_id"),
                            rs.getString("opened_at"),
                            rs.getInt("last_page"),
                            rs.getDouble("duration_seconds")
                    ));
                }
            }
        }
        return list;
    }
}
