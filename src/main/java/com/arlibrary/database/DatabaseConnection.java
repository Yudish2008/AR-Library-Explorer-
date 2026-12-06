package com.arlibrary.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Manages the SQLite JDBC connection, pure-Java schema initialization,
 * and a dedicated background worker thread for non-blocking database I/O.
 */
public final class DatabaseConnection implements AutoCloseable {

    private final Path databasePath;
    private final String jdbcUrl;
    private final ExecutorService dbExecutor;
    private Connection connection;

    public DatabaseConnection() {
        this(Path.of(System.getProperty("user.home"), ".arlibrary3d", "library.db"));
    }

    public DatabaseConnection(Path databasePath) {
        this.databasePath = databasePath;
        this.jdbcUrl = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        this.dbExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "ar-library-db-worker");
            t.setDaemon(true);
            return t;
        });
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Path parent = databasePath.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
            } catch (Exception e) {
                throw new SQLException("Failed to prepare SQLite directory", e);
            }
            connection = DriverManager.getConnection(jdbcUrl);
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON");
                stmt.execute("PRAGMA journal_mode = WAL");
            }
            initializeSchema(connection);
        }
        return connection;
    }

    public void initializeSync() throws SQLException {
        getConnection();
    }

    public CompletableFuture<Void> runAsync(Runnable task) {
        return CompletableFuture.runAsync(task, dbExecutor);
    }

    public <T> CompletableFuture<T> supplyAsync(Supplier<T> supplier) {
        return CompletableFuture.supplyAsync(supplier, dbExecutor);
    }

    public void flushAndAwait(long timeoutMillis) {
        try {
            dbExecutor.submit(() -> {
            }).get(timeoutMillis, TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
        }
    }

    @Override
    public synchronized void close() {
        dbExecutor.shutdown();
        try {
            dbExecutor.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
            connection = null;
        }
    }

    private static void initializeSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS authors (
                        name TEXT PRIMARY KEY
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS categories (
                        name TEXT PRIMARY KEY
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS books (
                        id TEXT PRIMARY KEY,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        cover_design TEXT NOT NULL,
                        page_count INTEGER NOT NULL,
                        FOREIGN KEY (author) REFERENCES authors(name),
                        FOREIGN KEY (category) REFERENCES categories(name)
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS reading_progress (
                        book_id TEXT PRIMARY KEY,
                        current_page INTEGER NOT NULL,
                        total_pages INTEGER NOT NULL,
                        reading_seconds REAL NOT NULL,
                        last_opened_at TEXT NOT NULL,
                        FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS bookmarks (
                        book_id TEXT NOT NULL,
                        page_number INTEGER NOT NULL,
                        label TEXT NOT NULL,
                        created_at TEXT NOT NULL,
                        PRIMARY KEY (book_id, page_number),
                        FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS reading_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        book_id TEXT NOT NULL,
                        opened_at TEXT NOT NULL,
                        last_page INTEGER NOT NULL,
                        duration_seconds REAL NOT NULL,
                        FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE
                    )
                    """);
        }
    }
}
