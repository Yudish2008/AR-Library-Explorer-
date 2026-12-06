package com.arlibrary.scene;

import com.arlibrary.book3d.Book3DModel;
import com.arlibrary.books.Book;
import com.arlibrary.books.BookInteraction;
import com.arlibrary.books.BookManager;
import com.arlibrary.character.BoyCharacter;
import com.arlibrary.character.CharacterController;
import com.arlibrary.character.CharacterState;
import com.arlibrary.database.BookDAO;
import com.arlibrary.database.BookmarkDAO;
import com.arlibrary.database.DatabaseConnection;
import com.arlibrary.database.ReadingProgressDAO;
import com.arlibrary.pageengine.PageAnimationManager;
import com.arlibrary.pageengine.ReadingGestureHandler;
import com.arlibrary.reading.BookmarkManager;
import com.arlibrary.reading.PageContentRenderer;
import com.arlibrary.reading.ReadingController;
import com.arlibrary.reading.ReadingProgressManager;
import com.arlibrary.utils.AssetManager;
import com.arlibrary.utils.CollisionDetector;
import com.arlibrary.utils.Configuration;
import javafx.scene.Group;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Coordinates the 3D {@link SubScene}, {@link LibraryEnvironment}, {@link BookManager},
 * {@link BookInteraction}, {@link BoyCharacter}, {@link CharacterController},
 * {@link Book3DModel}, {@link PageAnimationManager}, {@link ReadingGestureHandler},
 * {@link ReadingController}, SQLite JDBC DAOs, {@link LightingManager},
 * {@link CameraController}, and chair-sitting transitions.
 */
public final class LibraryScene {

    public enum SitTransitionPhase {
        NONE,
        PULLING_CHAIR,
        SITTING_DOWN,
        SEATED,
        STANDING_UP
    }

    private static final double PULL_DURATION = 0.40;
    private static final double SIT_DURATION = 0.45;
    private static final double STAND_DURATION = 0.40;
    private static final double CHAIR_PULL_OUT_OFFSET = 26.0;
    private static final double CHAIR_TUCKED_OFFSET = 10.0;

    private final Configuration configuration;
    private final AssetManager assetManager;
    private final LightingManager lightingManager;
    private final BookManager bookManager;
    private final BookInteraction bookInteraction;
    private final LibraryEnvironment environment;
    private final CollisionDetector collisionDetector;
    private final BoyCharacter boyCharacter;
    private final CharacterController characterController;
    private final CameraController cameraController;
    private final PageAnimationManager pageAnimationManager = new PageAnimationManager();
    private final ReadingGestureHandler readingGestureHandler = new ReadingGestureHandler();
    private final PageContentRenderer pageContentRenderer = new PageContentRenderer();
    private final BookmarkManager bookmarkManager = new BookmarkManager();
    private final ReadingProgressManager readingProgressManager = new ReadingProgressManager();
    private final ReadingController readingController;

    private final DatabaseConnection databaseConnection;
    private final BookDAO bookDAO;
    private final ReadingProgressDAO readingProgressDAO;
    private final BookmarkDAO bookmarkDAO;

    private final Group root3D;
    private final SubScene subScene;

    private LibraryEnvironment.ReadingStation activeTableStation;
    private LibraryEnvironment.ChairSlot activeChairSlot;
    private SitTransitionPhase sitPhase = SitTransitionPhase.NONE;
    private double sitPhaseTimer = 0.0;
    private double sitStartBoyX;
    private double sitStartBoyZ;

    private Book3DModel activeOpenBookModel;
    private double tableBookLocalX = 0.0;
    private double tableBookYaw = 90.0;

    public LibraryScene(Configuration configuration) {
        this(configuration, new DatabaseConnection());
    }

    public LibraryScene(Configuration configuration, DatabaseConnection databaseConnection) {
        this.configuration = configuration;
        this.databaseConnection = databaseConnection;
        this.bookDAO = new BookDAO(databaseConnection);
        this.readingProgressDAO = new ReadingProgressDAO(databaseConnection);
        this.bookmarkDAO = new BookmarkDAO(databaseConnection);

        this.assetManager = new AssetManager();
        this.lightingManager = new LightingManager(assetManager);
        this.lightingManager.setLowGraphicsMode(configuration.isLowGraphicsMode());
        this.bookManager = new BookManager();
        this.bookInteraction = new BookInteraction(bookManager);
        this.environment = new LibraryEnvironment(assetManager, lightingManager, bookManager);

        this.collisionDetector = new CollisionDetector(
                -LibraryEnvironment.HALF_WIDTH + 24,
                LibraryEnvironment.HALF_WIDTH - 24,
                -LibraryEnvironment.HALF_DEPTH + 24,
                LibraryEnvironment.HALF_DEPTH - 24,
                environment.getObstacles()
        );

        this.boyCharacter = new BoyCharacter();
        this.characterController = new CharacterController(boyCharacter, collisionDetector);
        this.cameraController = new CameraController();

        this.cameraController.setRoomBounds(
                -LibraryEnvironment.HALF_WIDTH + 35,
                LibraryEnvironment.HALF_WIDTH - 35,
                -LibraryEnvironment.WALL_HEIGHT + 35,
                -30,
                -LibraryEnvironment.HALF_DEPTH - 220,
                LibraryEnvironment.HALF_DEPTH - 35
        );
        this.cameraController.updateFollowTarget(
                boyCharacter.getX(),
                boyCharacter.getY(),
                boyCharacter.getZ()
        );
        this.cameraController.snapToPose(
                boyCharacter.getX(),
                boyCharacter.getY() - 185,
                boyCharacter.getZ() - 220,
                0,
                -15
        );

        this.root3D = new Group(
                environment.getRootGroup(),
                boyCharacter.getRootGroup(),
                lightingManager.getLightingGroup()
        );

        SceneAntialiasing antialiasing = configuration.isAntialiasingEnabled()
                ? SceneAntialiasing.BALANCED
                : SceneAntialiasing.DISABLED;

        this.subScene = new SubScene(
                root3D,
                Configuration.DEFAULT_WINDOW_WIDTH,
                Configuration.DEFAULT_WINDOW_HEIGHT,
                true,
                antialiasing
        );
        this.subScene.setCamera(cameraController.getCamera());
        this.bookInteraction.attachToSubScene(subScene);
        this.readingGestureHandler.attach(subScene, cameraController);

        this.readingController = new ReadingController(
                pageContentRenderer,
                bookmarkManager,
                readingProgressManager,
                readingGestureHandler
        );
        this.readingController.attachPersistence(databaseConnection, readingProgressDAO, bookmarkDAO);

        seedCatalogInBackground();
        updateBackgroundColor();
    }

    private void seedCatalogInBackground() {
        List<Book> catalogSnapshot = List.copyOf(bookManager.getAllBooks());
        databaseConnection.runAsync(() -> {
            try {
                bookDAO.upsertBooksBatch(catalogSnapshot);
            } catch (SQLException ignored) {
            }
        });
    }

    public Configuration getConfiguration() {
        return configuration;
    }

    public SubScene getSubScene() {
        return subScene;
    }

    public Group getRoot3D() {
        return root3D;
    }

    public LibraryEnvironment getEnvironment() {
        return environment;
    }

    public BookManager getBookManager() {
        return bookManager;
    }

    public BookInteraction getBookInteraction() {
        return bookInteraction;
    }

    public LightingManager getLightingManager() {
        return lightingManager;
    }

    public CameraController getCameraController() {
        return cameraController;
    }

    public BoyCharacter getBoyCharacter() {
        return boyCharacter;
    }

    public CharacterController getCharacterController() {
        return characterController;
    }

    public CollisionDetector getCollisionDetector() {
        return collisionDetector;
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }

    public PageAnimationManager getPageAnimationManager() {
        return pageAnimationManager;
    }

    public ReadingGestureHandler getReadingGestureHandler() {
        return readingGestureHandler;
    }

    public ReadingController getReadingController() {
        return readingController;
    }

    public PageContentRenderer getPageContentRenderer() {
        return pageContentRenderer;
    }

    public BookmarkManager getBookmarkManager() {
        return bookmarkManager;
    }

    public ReadingProgressManager getReadingProgressManager() {
        return readingProgressManager;
    }

    public DatabaseConnection getDatabaseConnection() {
        return databaseConnection;
    }

    public BookDAO getBookDAO() {
        return bookDAO;
    }

    public ReadingProgressDAO getReadingProgressDAO() {
        return readingProgressDAO;
    }

    public BookmarkDAO getBookmarkDAO() {
        return bookmarkDAO;
    }

    public LibraryEnvironment.ReadingStation getActiveTableStation() {
        return activeTableStation;
    }

    public LibraryEnvironment.ChairSlot getActiveChairSlot() {
        return activeChairSlot;
    }

    public SitTransitionPhase getSitPhase() {
        return sitPhase;
    }

    public Book3DModel getActiveOpenBookModel() {
        return activeOpenBookModel;
    }

    public int getCurrentLeftSpreadPage() {
        return readingController.getCurrentLeftPage();
    }

    public Optional<ReadingProgressDAO.SavedProgress> findMostRecentSavedProgress() {
        try {
            databaseConnection.flushAndAwait(1500);
            return readingProgressDAO.findMostRecentProgress();
        } catch (SQLException e) {
            return Optional.empty();
        }
    }

    public Book findBookById(String bookId) {
        if (bookId == null) {
            return null;
        }
        for (Book b : bookManager.getAllBooks()) {
            if (bookId.equals(b.getId())) {
                return b;
            }
        }
        return null;
    }

    /**
     * Resumes reading a saved book directly at Table-1: seats the boy,
     * places and opens the 3D hardcover book at its saved SQLite page,
     * and focuses the camera onto the spread.
     */
    public boolean resumeBookById(String bookId) {
        Book book = findBookById(bookId);
        if (book == null || environment.getReadingStations().isEmpty()) {
            return false;
        }
        if (bookManager.getCarriedBook() != null) {
            bookInteraction.returnCarriedBookToShelf(boyCharacter.getCarryAnchor());
        }
        if (sitPhase == SitTransitionPhase.SEATED) {
            closeOpenBookIfPresent();
        }

        LibraryEnvironment.ReadingStation station = environment.getReadingStations().get(0);
        LibraryEnvironment.ChairSlot chair = station.leftChair();

        this.activeTableStation = station;
        this.activeChairSlot = chair;
        this.tableBookLocalX = chair.outwardSignX() * 44.0;
        this.tableBookYaw = chair.facingYawDegrees();

        double seatX = chair.restX() + chair.outwardSignX() * CHAIR_TUCKED_OFFSET;
        chair.chairGroup().setTranslateX(seatX);
        characterController.setCarryingBook(false);
        characterController.enterSittingState(seatX, chair.restZ(), chair.facingYawDegrees(), true);
        sitPhase = SitTransitionPhase.SEATED;

        book.setPickedUp(true);
        bookManager.setTableBook(book);
        activeOpenBookModel = null;
        openTableBook();
        if (activeOpenBookModel != null) {
            activeOpenBookModel.setOpenProgressImmediate(1.0);
            readingController.refreshSpreadTextures();
        }
        focusCameraOnActiveBook();
        return true;
    }

    public void shutdown() {
        readingController.closeActiveSession();
        databaseConnection.flushAndAwait(2000);
        databaseConnection.close();
    }

    public String handleInteract() {
        if (characterController.getState() == CharacterState.ENTERING
                || characterController.getState() == CharacterState.PICKING_UP) {
            return "Please wait for current movement to finish.";
        }

        if (sitPhase == SitTransitionPhase.SEATED) {
            closeOpenBookIfPresent();
            startStandUpSequence();
            return "Standing up from " + activeTableStation.tableLabel() + "...";
        }

        if (sitPhase != SitTransitionPhase.NONE) {
            return "Chair animation in progress...";
        }

        double boyX = boyCharacter.getX();
        double boyZ = boyCharacter.getZ();

        LibraryEnvironment.ReadingStation nearStation =
                environment.findNearestReadingStation(boyX, boyZ, BookInteraction.TABLE_INTERACTION_RANGE + 30.0);
        if (nearStation != null) {
            startSitDownSequence(nearStation);
            return "Pulling out chair at " + nearStation.tableLabel() + "...";
        }

        Book selected = bookInteraction.selectNearestBook(boyX, boyZ);
        if (selected != null) {
            return "Selected \"" + selected.getTitle() + "\" — press SPACE to pick up.";
        }
        return "Walk near a bookshelf or reading table to interact (E).";
    }

    public String openTableBook() {
        Book tableBook = bookManager.getTableBook();
        if (tableBook == null || activeTableStation == null) {
            return "Place a book on the reading table first.";
        }
        if (activeOpenBookModel == null) {
            activeOpenBookModel = new Book3DModel(tableBook);
            pageAnimationManager.clear();
            pageAnimationManager.registerController(activeOpenBookModel.getPageTurnController());

            Group anchor = activeTableStation.tableBookAnchor();
            anchor.getChildren().clear();

            Group modelRoot = activeOpenBookModel.getRootGroup();
            modelRoot.setTranslateX(tableBookLocalX);
            modelRoot.getTransforms().add(new Rotate(tableBookYaw, Rotate.Y_AXIS));
            anchor.getChildren().add(modelRoot);
        }

        readingController.openBook(tableBook, activeOpenBookModel);
        activeOpenBookModel.setTargetOpenProgress(1.0);
        characterController.setReadingPose(true);
        focusCameraOnActiveBook();
        return "Opening \"" + tableBook.getTitle() + "\"...";
    }

    public void closeOpenBookIfPresent() {
        if (cameraController.getMode() == CameraController.Mode.BOOK_FOCUS) {
            cameraController.setMode(CameraController.Mode.FOLLOW_TARGET);
        }
        if (activeOpenBookModel != null) {
            activeOpenBookModel.getPageTurnController().cancelImmediate();
            activeOpenBookModel.setTargetOpenProgress(0.0);
        }
        readingController.closeActiveSession();
    }

    public String handlePickupOrPlaceBook() {
        if (sitPhase == SitTransitionPhase.SEATED && bookManager.getTableBook() != null) {
            return openTableBook();
        }

        double boyX = boyCharacter.getX();
        double boyZ = boyCharacter.getZ();

        Book carried = bookManager.getCarriedBook();
        if (carried != null) {
            LibraryEnvironment.ReadingStation station =
                    environment.findNearestReadingStation(boyX, boyZ, BookInteraction.TABLE_INTERACTION_RANGE + 20.0);
            if (station != null) {
                if (placeCarriedBookAtStation(station, activeChairSlot)) {
                    characterController.setCarryingBook(false);
                    characterController.setReadingPose(true);
                    return "Placed \"" + carried.getTitle() + "\" on " + station.tableLabel() + ".";
                }
            }

            if (bookManager.distanceToBook(carried, boyX, boyZ) <= BookInteraction.INTERACTION_RANGE + 25.0) {
                if (bookInteraction.returnCarriedBookToShelf(boyCharacter.getCarryAnchor())) {
                    characterController.setCarryingBook(false);
                    return "Returned \"" + carried.getTitle() + "\" to shelf.";
                }
            }
            return "Carry \"" + carried.getTitle() + "\" to a reading table or its shelf to place it.";
        }

        if (sitPhase != SitTransitionPhase.NONE) {
            return "Stand up (E) before picking up a book from a shelf.";
        }

        Book candidate = bookManager.getSelectedBook();
        if (candidate == null || !bookInteraction.isWithinPickupRange(candidate, boyX, boyZ)) {
            candidate = bookInteraction.selectNearestBook(boyX, boyZ);
        }
        if (candidate == null) {
            return "Walk closer to a bookshelf to pick up a book.";
        }

        final Book targetBook = candidate;
        double[] bookXZ = bookManager.computeWorldXZ(targetBook);
        characterController.startPickupAnimation(bookXZ[0], bookXZ[1], () -> {
            if (bookInteraction.attachBookToCarryAnchor(targetBook, boyCharacter.getCarryAnchor())) {
                characterController.setCarryingBook(true);
            }
        });
        return "Picking up \"" + targetBook.getTitle() + "\"...";
    }

    public void toggleDayNightMode() {
        lightingManager.toggleNightMode();
        environment.updateAtmosphere(lightingManager.isNightMode());
        readingController.setNightMode(lightingManager.isNightMode());
        updateBackgroundColor();
    }

    public void toggleLowGraphicsMode() {
        boolean next = !configuration.isLowGraphicsMode();
        configuration.setLowGraphicsMode(next);
        lightingManager.setLowGraphicsMode(next);
    }

    public void update(double deltaSeconds) {
        updateSitTransition(deltaSeconds);
        characterController.update(deltaSeconds, cameraController.getActiveControlYawDegrees());
        if (activeOpenBookModel != null) {
            activeOpenBookModel.update(deltaSeconds);
        }
        pageAnimationManager.update(deltaSeconds);

        boolean activelyReading = (sitPhase == SitTransitionPhase.SEATED)
                && readingController.isReadingActive()
                && cameraController.getMode() == CameraController.Mode.BOOK_FOCUS;
        readingController.tick(deltaSeconds, activelyReading);

        if (cameraController.getMode() == CameraController.Mode.BOOK_FOCUS && activeTableStation != null) {
            focusCameraOnActiveBook();
        } else {
            cameraController.updateFollowTarget(
                    boyCharacter.getX(),
                    boyCharacter.getY(),
                    boyCharacter.getZ()
            );
        }
        cameraController.update(deltaSeconds);
    }

    private void focusCameraOnActiveBook() {
        if (activeTableStation == null) {
            return;
        }
        cameraController.focusOnOpenBook(
                activeTableStation.tableX() + tableBookLocalX,
                activeTableStation.tableTopY(),
                activeTableStation.tableZ(),
                tableBookYaw
        );
    }

    private void startSitDownSequence(LibraryEnvironment.ReadingStation station) {
        this.activeTableStation = station;
        this.activeChairSlot = station.nearestChair(boyCharacter.getX(), boyCharacter.getZ());
        this.sitStartBoyX = boyCharacter.getX();
        this.sitStartBoyZ = boyCharacter.getZ();
        this.sitPhase = SitTransitionPhase.PULLING_CHAIR;
        this.sitPhaseTimer = 0.0;
        characterController.clearMovementInputs();
        boyCharacter.setYawDegrees(activeChairSlot.facingYawDegrees());
    }

    private void startStandUpSequence() {
        this.sitStartBoyX = boyCharacter.getX();
        this.sitStartBoyZ = boyCharacter.getZ();
        this.sitPhase = SitTransitionPhase.STANDING_UP;
        this.sitPhaseTimer = 0.0;
        double standX = activeChairSlot.restX() + activeChairSlot.outwardSignX() * 44.0;
        characterController.standUp(standX, activeChairSlot.restZ());
        boyCharacter.setPosition(sitStartBoyX, 0, sitStartBoyZ);
    }

    private void updateSitTransition(double deltaSeconds) {
        if (sitPhase == SitTransitionPhase.NONE || sitPhase == SitTransitionPhase.SEATED) {
            return;
        }
        sitPhaseTimer += deltaSeconds;
        LibraryEnvironment.ChairSlot chair = activeChairSlot;
        double outward = chair.outwardSignX();

        if (sitPhase == SitTransitionPhase.PULLING_CHAIR) {
            double t = Math.min(1.0, sitPhaseTimer / PULL_DURATION);
            double chairX = chair.restX() + outward * (CHAIR_PULL_OUT_OFFSET * t);
            chair.chairGroup().setTranslateX(chairX);

            double approachX = chair.restX() + outward * 38.0;
            boyCharacter.setPosition(
                    lerp(sitStartBoyX, approachX, t),
                    0,
                    lerp(sitStartBoyZ, chair.restZ(), t)
            );
            boyCharacter.setYawDegrees(chair.facingYawDegrees());

            if (t >= 1.0) {
                sitStartBoyX = boyCharacter.getX();
                sitStartBoyZ = boyCharacter.getZ();
                sitPhase = SitTransitionPhase.SITTING_DOWN;
                sitPhaseTimer = 0.0;
                characterController.enterSittingState(
                        sitStartBoyX,
                        sitStartBoyZ,
                        chair.facingYawDegrees(),
                        bookManager.getTableBook() != null || bookManager.getCarriedBook() != null
                );
            }
        } else if (sitPhase == SitTransitionPhase.SITTING_DOWN) {
            double t = Math.min(1.0, sitPhaseTimer / SIT_DURATION);
            double chairX = chair.restX() + outward * lerp(CHAIR_PULL_OUT_OFFSET, CHAIR_TUCKED_OFFSET, t);
            chair.chairGroup().setTranslateX(chairX);

            double seatX = chair.restX() + outward * CHAIR_TUCKED_OFFSET;
            boyCharacter.setPosition(
                    lerp(sitStartBoyX, seatX, t),
                    0,
                    lerp(sitStartBoyZ, chair.restZ(), t)
            );

            if (t >= 1.0) {
                sitPhase = SitTransitionPhase.SEATED;
                tableBookLocalX = chair.outwardSignX() * 44.0;
                tableBookYaw = chair.facingYawDegrees();
                if (bookManager.getCarriedBook() != null) {
                    placeCarriedBookAtStation(activeTableStation, chair);
                    characterController.setCarryingBook(false);
                }
                if (bookManager.getTableBook() != null) {
                    openTableBook();
                } else {
                    characterController.setReadingPose(false);
                }
            }
        } else if (sitPhase == SitTransitionPhase.STANDING_UP) {
            double t = Math.min(1.0, sitPhaseTimer / STAND_DURATION);
            double chairX = chair.restX() + outward * lerp(CHAIR_TUCKED_OFFSET, 0.0, t);
            chair.chairGroup().setTranslateX(chairX);

            double standX = chair.restX() + outward * 44.0;
            boyCharacter.setPosition(
                    lerp(sitStartBoyX, standX, t),
                    0,
                    lerp(sitStartBoyZ, chair.restZ(), t)
            );

            if (t >= 1.0) {
                chair.chairGroup().setTranslateX(chair.restX());
                sitPhase = SitTransitionPhase.NONE;
                activeChairSlot = null;
            }
        }
    }

    private boolean placeCarriedBookAtStation(
            LibraryEnvironment.ReadingStation station,
            LibraryEnvironment.ChairSlot chair
    ) {
        if (!bookInteraction.placeCarriedBookOnTable(boyCharacter.getCarryAnchor(), station.tableBookAnchor())) {
            return false;
        }
        activeTableStation = station;
        activeOpenBookModel = null;
        if (chair != null) {
            tableBookLocalX = chair.outwardSignX() * 44.0;
            tableBookYaw = chair.facingYawDegrees();
        }
        Group prop = bookInteraction.getActivePropGroup();
        if (prop != null) {
            prop.setTranslateX(tableBookLocalX);
        }
        return true;
    }

    private void updateBackgroundColor() {
        subScene.setFill(lightingManager.isNightMode()
                ? Color.rgb(18, 22, 34)
                : Color.rgb(174, 202, 230));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
