package com.arlibrary.reading;

import com.arlibrary.book3d.Book3DModel;
import com.arlibrary.books.Book;
import com.arlibrary.database.BookmarkDAO;
import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.database.ReadingProgressDAO;
import com.arlibrary.pageengine.PageTurnController;
import com.arlibrary.pageengine.ReadingGestureHandler;
import javafx.scene.image.Image;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Coordinates the active book reading session: spread tracking, chapter jumps,
 * bookmark toggling, live reading timer, background SQLite persistence,
 * resume-after-restart support, and 3D page-turn texture preparation.
 */
public final class ReadingController implements ReadingGestureHandler.TurnLifecycleDelegate {

    private final PageContentRenderer contentRenderer;
    private final BookmarkManager bookmarkManager;
    private final ReadingProgressManager progressManager;
    private final ReadingGestureHandler gestureHandler;

    private DatabaseConnection dbConnection;
    private ReadingProgressDAO progressDAO;
    private BookmarkDAO bookmarkDAO;

    private Book activeBook;
    private Book3DModel activeBookModel;
    private int currentLeftPage = 0;
    private double autosaveAccumulator = 0.0;
    private Runnable onStateChanged;

    public ReadingController(
            PageContentRenderer contentRenderer,
            BookmarkManager bookmarkManager,
            ReadingProgressManager progressManager,
            ReadingGestureHandler gestureHandler
    ) {
        this.contentRenderer = contentRenderer;
        this.bookmarkManager = bookmarkManager;
        this.progressManager = progressManager;
        this.gestureHandler = gestureHandler;
        this.gestureHandler.setTurnLifecycleDelegate(this);
    }

    public void attachPersistence(
            DatabaseConnection dbConnection,
            ReadingProgressDAO progressDAO,
            BookmarkDAO bookmarkDAO
    ) {
        this.dbConnection = dbConnection;
        this.progressDAO = progressDAO;
        this.bookmarkDAO = bookmarkDAO;
    }

    public void setOnStateChanged(Runnable onStateChanged) {
        this.onStateChanged = onStateChanged;
    }

    public PageContentRenderer getContentRenderer() {
        return contentRenderer;
    }

    public BookmarkManager getBookmarkManager() {
        return bookmarkManager;
    }

    public ReadingProgressManager getProgressManager() {
        return progressManager;
    }

    public Book getActiveBook() {
        return activeBook;
    }

    public Book3DModel getActiveBookModel() {
        return activeBookModel;
    }

    public int getCurrentLeftPage() {
        return currentLeftPage;
    }

    public int getCurrentRightPage() {
        return currentLeftPage + 1;
    }

    public boolean isReadingActive() {
        return activeBook != null && activeBookModel != null;
    }

    public void openBook(Book book, Book3DModel bookModel) {
        this.activeBook = book;
        this.activeBookModel = bookModel;
        this.autosaveAccumulator = 0.0;
        if (book == null || bookModel == null) {
            gestureHandler.setActiveBookModel(null);
            notifyChanged();
            return;
        }

        restoreBookStateFromDatabase(book);

        ReadingProgressManager.ProgressRecord record =
                progressManager.getOrCreate(book.getId(), book.getPageCount());
        this.currentLeftPage = normalizeEvenSpreadPage(record.getCurrentPage(), book.getPageCount());
        gestureHandler.setActiveBookModel(bookModel);
        refreshSpreadTextures();
        persistProgressAsync();
        notifyChanged();
    }

    public void closeActiveSession() {
        if (activeBook != null) {
            persistProgressAndHistoryAsync();
        }
        this.activeBook = null;
        this.activeBookModel = null;
        gestureHandler.setActiveBookModel(null);
        notifyChanged();
    }

    public boolean nextPage() {
        return gestureHandler.triggerKeyboardTurn(true);
    }

    public boolean previousPage() {
        return gestureHandler.triggerKeyboardTurn(false);
    }

    public void jumpToPage(int targetPage) {
        if (activeBook == null || activeBookModel == null) {
            return;
        }
        if (activeBookModel.getPageTurnController().isBusy()) {
            activeBookModel.getPageTurnController().cancelImmediate();
        }
        currentLeftPage = normalizeEvenSpreadPage(targetPage, activeBook.getPageCount());
        syncProgressRecord();
        persistProgressAsync();
        refreshSpreadTextures();
        notifyChanged();
    }

    public void jumpToChapter(PageContentRenderer.ChapterInfo chapter) {
        if (chapter != null) {
            jumpToPage(chapter.startPage());
        }
    }

    public boolean toggleCurrentBookmark() {
        if (activeBook == null) {
            return false;
        }
        int pageToMark = Math.min(activeBook.getPageCount(), Math.max(1, currentLeftPage + 1));
        String bookId = activeBook.getId();
        boolean added = bookmarkManager.toggleBookmark(
                bookId,
                pageToMark,
                "Spread " + currentLeftPage + "-" + (currentLeftPage + 1)
        );
        persistBookmarkChangeAsync(bookId, pageToMark, added);
        refreshSpreadTextures();
        notifyChanged();
        return added;
    }

    public boolean isCurrentSpreadBookmarked() {
        if (activeBook == null) {
            return false;
        }
        return bookmarkManager.isBookmarked(activeBook.getId(), currentLeftPage)
                || bookmarkManager.isBookmarked(activeBook.getId(), currentLeftPage + 1);
    }

    public List<PageContentRenderer.ChapterInfo> getActiveChapters() {
        return (activeBook != null) ? contentRenderer.getChapters(activeBook) : Collections.emptyList();
    }

    public List<BookmarkManager.BookmarkEntry> getActiveBookmarks() {
        return (activeBook != null) ? bookmarkManager.getBookmarks(activeBook.getId()) : Collections.emptyList();
    }

    public double getCompletionFraction() {
        if (activeBook == null || activeBook.getPageCount() <= 0) {
            return 0.0;
        }
        return Math.min(1.0, (double) Math.max(1, currentLeftPage + 1) / activeBook.getPageCount());
    }

    public String getFormattedReadingTime() {
        if (activeBook == null) {
            return "00:00";
        }
        ReadingProgressManager.ProgressRecord record = progressManager.get(activeBook.getId());
        return (record != null) ? ReadingProgressManager.formatDuration(record.getReadingSeconds()) : "00:00";
    }

    public void setFontScale(double scale) {
        contentRenderer.setFontScale(scale);
        refreshSpreadTextures();
        notifyChanged();
    }

    public void setNightMode(boolean nightMode) {
        contentRenderer.setNightMode(nightMode);
        refreshSpreadTextures();
        notifyChanged();
    }

    public void tick(double deltaSeconds, boolean activelyReading) {
        if (activelyReading && activeBook != null) {
            progressManager.tickReadingTimer(activeBook.getId(), deltaSeconds);
            autosaveAccumulator += deltaSeconds;
            if (autosaveAccumulator >= 10.0) {
                autosaveAccumulator = 0.0;
                persistProgressAsync();
            }
        }
    }

    public void refreshSpreadTextures() {
        if (activeBook == null || activeBookModel == null) {
            return;
        }
        Image leftImg = renderSpreadPage(activeBook, currentLeftPage, true);
        Image rightImg = renderSpreadPage(activeBook, currentLeftPage + 1, false);
        activeBookModel.updateReadingSpreadImages(leftImg, rightImg, getCompletionFraction());
    }

    @Override
    public boolean canTurn(boolean forwardRightToLeft) {
        if (activeBook == null) {
            return false;
        }
        if (forwardRightToLeft) {
            return currentLeftPage + 2 <= activeBook.getPageCount();
        }
        return currentLeftPage >= 2;
    }

    @Override
    public void onTurnStarting(boolean forwardRightToLeft, PageTurnController controller, Book3DModel bookModel) {
        if (activeBook == null) {
            return;
        }
        if (forwardRightToLeft) {
            int currentRight = currentLeftPage + 1;
            int nextLeft = currentLeftPage + 2;
            int nextRight = currentLeftPage + 3;

            controller.setTurnPageTextures(
                    renderSpreadPage(activeBook, currentRight, false),
                    renderSpreadPage(activeBook, nextLeft, true)
            );
            bookModel.getRightPage().setPageImage(renderSpreadPage(activeBook, nextRight, false));
        } else {
            int currentLeft = currentLeftPage;
            int prevRight = currentLeftPage - 1;
            int prevLeft = currentLeftPage - 2;

            controller.setTurnPageTextures(
                    renderSpreadPage(activeBook, prevRight, false),
                    renderSpreadPage(activeBook, currentLeft, true)
            );
            bookModel.getLeftPage().setPageImage(renderSpreadPage(activeBook, prevLeft, true));
        }
    }

    @Override
    public void onTurnFinished(boolean committed, boolean forwardRightToLeft, Book3DModel bookModel) {
        if (committed && activeBook != null) {
            currentLeftPage += forwardRightToLeft ? 2 : -2;
            currentLeftPage = normalizeEvenSpreadPage(currentLeftPage, activeBook.getPageCount());
            syncProgressRecord();
            persistProgressAsync();
        }
        refreshSpreadTextures();
        notifyChanged();
    }

    private void restoreBookStateFromDatabase(Book book) {
        if (progressDAO != null) {
            try {
                Optional<ReadingProgressDAO.SavedProgress> saved = progressDAO.findByBookId(book.getId());
                if (saved.isPresent()) {
                    ReadingProgressDAO.SavedProgress sp = saved.get();
                    progressManager.updateProgress(book.getId(), sp.currentPage(), book.getPageCount(), sp.readingSeconds());
                }
            } catch (SQLException ignored) {
            }
        }
        if (bookmarkDAO != null) {
            try {
                List<BookmarkManager.BookmarkEntry> savedMarks = bookmarkDAO.findByBookId(book.getId());
                for (BookmarkManager.BookmarkEntry entry : savedMarks) {
                    bookmarkManager.putBookmark(entry);
                }
            } catch (SQLException ignored) {
            }
        }
    }

    private void persistProgressAsync() {
        if (dbConnection == null || progressDAO == null || activeBook == null) {
            return;
        }
        String bookId = activeBook.getId();
        int totalPages = activeBook.getPageCount();
        ReadingProgressManager.ProgressRecord rec = progressManager.getOrCreate(bookId, totalPages);
        int pageSnapshot = rec.getCurrentPage();
        double secondsSnapshot = rec.getReadingSeconds();

        dbConnection.runAsync(() -> {
            try {
                progressDAO.saveProgress(bookId, pageSnapshot, totalPages, secondsSnapshot);
            } catch (SQLException ignored) {
            }
        });
    }

    private void persistProgressAndHistoryAsync() {
        if (dbConnection == null || progressDAO == null || activeBook == null) {
            return;
        }
        String bookId = activeBook.getId();
        int totalPages = activeBook.getPageCount();
        ReadingProgressManager.ProgressRecord rec = progressManager.getOrCreate(bookId, totalPages);
        int pageSnapshot = rec.getCurrentPage();
        double secondsSnapshot = rec.getReadingSeconds();

        dbConnection.runAsync(() -> {
            try {
                progressDAO.saveProgress(bookId, pageSnapshot, totalPages, secondsSnapshot);
                progressDAO.recordHistory(bookId, pageSnapshot, secondsSnapshot);
            } catch (SQLException ignored) {
            }
        });
    }

    private void persistBookmarkChangeAsync(String bookId, int pageNumber, boolean added) {
        if (dbConnection == null || bookmarkDAO == null) {
            return;
        }
        BookmarkManager.BookmarkEntry entrySnapshot = null;
        if (added) {
            for (BookmarkManager.BookmarkEntry e : bookmarkManager.getBookmarks(bookId)) {
                if (e.pageNumber() == pageNumber) {
                    entrySnapshot = e;
                    break;
                }
            }
        }
        final BookmarkManager.BookmarkEntry toSave = entrySnapshot;
        dbConnection.runAsync(() -> {
            try {
                if (added && toSave != null) {
                    bookmarkDAO.saveBookmark(toSave);
                } else {
                    bookmarkDAO.deleteBookmark(bookId, pageNumber);
                }
            } catch (SQLException ignored) {
            }
        });
    }

    private Image renderSpreadPage(Book book, int pageNumber, boolean leftSide) {
        boolean marked = bookmarkManager.isBookmarked(book.getId(), pageNumber);
        return contentRenderer.renderPage(book, pageNumber, leftSide, marked);
    }

    private void syncProgressRecord() {
        if (activeBook == null) {
            return;
        }
        ReadingProgressManager.ProgressRecord record =
                progressManager.getOrCreate(activeBook.getId(), activeBook.getPageCount());
        record.setCurrentPage(currentLeftPage);
    }

    private static int normalizeEvenSpreadPage(int page, int totalPages) {
        int maxEven = (totalPages % 2 == 0) ? totalPages : (totalPages - 1);
        int clamped = Math.max(0, Math.min(Math.max(0, maxEven), page));
        return (clamped % 2 == 0) ? clamped : (clamped - 1);
    }

    private void notifyChanged() {
        if (onStateChanged != null) {
            onStateChanged.run();
        }
    }
}
