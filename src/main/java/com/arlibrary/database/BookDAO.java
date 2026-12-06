package com.arlibrary.database;

import com.arlibrary.books.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for persisting books, authors, and categories in SQLite.
 */
public final class BookDAO {

    private final DatabaseConnection dbConnection;

    public BookDAO(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    public void upsertBooksBatch(List<Book> books) throws SQLException {
        if (books == null || books.isEmpty()) {
            return;
        }
        Connection conn = dbConnection.getConnection();
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (
                PreparedStatement insertAuthor = conn.prepareStatement(
                        "INSERT OR IGNORE INTO authors (name) VALUES (?)");
                PreparedStatement insertCategory = conn.prepareStatement(
                        "INSERT OR IGNORE INTO categories (name) VALUES (?)");
                PreparedStatement upsertBook = conn.prepareStatement("""
                        INSERT INTO books (id, title, author, category, description, cover_design, page_count)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT(id) DO UPDATE SET
                            title = excluded.title,
                            author = excluded.author,
                            category = excluded.category,
                            description = excluded.description,
                            cover_design = excluded.cover_design,
                            page_count = excluded.page_count
                        """)
        ) {
            for (Book book : books) {
                insertAuthor.setString(1, book.getAuthor());
                insertAuthor.addBatch();

                insertCategory.setString(1, book.getCategory());
                insertCategory.addBatch();

                upsertBook.setString(1, book.getId());
                upsertBook.setString(2, book.getTitle());
                upsertBook.setString(3, book.getAuthor());
                upsertBook.setString(4, book.getCategory());
                upsertBook.setString(5, book.getDescription());
                upsertBook.setString(6, book.getCoverDesign());
                upsertBook.setInt(7, book.getPageCount());
                upsertBook.addBatch();
            }
            insertAuthor.executeBatch();
            insertCategory.executeBatch();
            upsertBook.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    public int countBooks() throws SQLException {
        Connection conn = dbConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM books");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<String> listCategories() throws SQLException {
        Connection conn = dbConnection.getConnection();
        List<String> categories = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM categories ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString(1));
            }
        }
        return categories;
    }

    public List<String> listAuthors() throws SQLException {
        Connection conn = dbConnection.getConnection();
        List<String> authors = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM authors ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                authors.add(rs.getString(1));
            }
        }
        return authors;
    }
}
