package com.arlibrary.reading;

import java.util.HashMap;
import java.util.Map;

/**
 * Tracks per-book current spread page, completion percentage, and live reading timer.
 */
public final class ReadingProgressManager {

    public static final class ProgressRecord {
        private final String bookId;
        private int currentPage;
        private int totalPages;
        private double readingSeconds;

        public ProgressRecord(String bookId, int currentPage, int totalPages, double readingSeconds) {
            this.bookId = bookId;
            this.currentPage = Math.max(0, currentPage);
            this.totalPages = Math.max(1, totalPages);
            this.readingSeconds = Math.max(0.0, readingSeconds);
        }

        public String getBookId() {
            return bookId;
        }

        public int getCurrentPage() {
            return currentPage;
        }

        public void setCurrentPage(int currentPage) {
            this.currentPage = Math.max(0, Math.min(totalPages, currentPage));
        }

        public int getTotalPages() {
            return totalPages;
        }

        public void setTotalPages(int totalPages) {
            this.totalPages = Math.max(1, totalPages);
        }

        public double getReadingSeconds() {
            return readingSeconds;
        }

        public void addReadingSeconds(double deltaSeconds) {
            this.readingSeconds += Math.max(0.0, deltaSeconds);
        }

        public double getCompletionFraction() {
            return Math.min(1.0, (double) Math.max(1, currentPage + 1) / totalPages);
        }
    }

    private final Map<String, ProgressRecord> progressByBook = new HashMap<>();

    public ProgressRecord getOrCreate(String bookId, int totalPages) {
        return progressByBook.computeIfAbsent(bookId, id -> new ProgressRecord(id, 0, totalPages, 0.0));
    }

    public ProgressRecord get(String bookId) {
        return progressByBook.get(bookId);
    }

    public void updateProgress(String bookId, int currentPage, int totalPages, double readingSeconds) {
        ProgressRecord record = getOrCreate(bookId, totalPages);
        record.setTotalPages(totalPages);
        record.setCurrentPage(currentPage);
        record.readingSeconds = Math.max(0.0, readingSeconds);
    }

    public void tickReadingTimer(String bookId, double deltaSeconds) {
        ProgressRecord record = progressByBook.get(bookId);
        if (record != null) {
            record.addReadingSeconds(deltaSeconds);
        }
    }

    public static String formatDuration(double seconds) {
        int totalSec = Math.max(0, (int) Math.floor(seconds));
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        return String.format("%02d:%02d", mins, secs);
    }
}
