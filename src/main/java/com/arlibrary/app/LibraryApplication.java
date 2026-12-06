package com.arlibrary.app;

import com.arlibrary.book3d.Book3DModel;
import com.arlibrary.books.Book;
import com.arlibrary.books.BookInteraction;
import com.arlibrary.character.BoyCharacter;
import com.arlibrary.character.CharacterController;
import com.arlibrary.database.ReadingProgressDAO;
import com.arlibrary.pageengine.PageTurnState;
import com.arlibrary.scene.CameraController;
import com.arlibrary.scene.LibraryEnvironment;
import com.arlibrary.scene.LibraryScene;
import com.arlibrary.ui.BookInformationPanel;
import com.arlibrary.ui.MainMenu;
import com.arlibrary.ui.ReadingPanel;
import com.arlibrary.ui.SettingsPanel;
import com.arlibrary.utils.Configuration;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Main JavaFX Application class (Stage 12: Full System Integration).
 * Integrates {@link MainMenu} (launch/pause + SQLite Resume Last Book),
 * the 3D library simulation, 3D page-swiping reader, companion panels, and settings.
 */
public class LibraryApplication extends Application {

    private static final String SMOKE_TEST_ARG = "--smoke-test";

    private final Configuration configuration = new Configuration();
    private final Set<KeyCode> activeKeys = new HashSet<>();

    private LibraryScene libraryScene;
    private BookInformationPanel bookInfoPanel;
    private ReadingPanel readingPanel;
    private SettingsPanel settingsPanel;
    private MainMenu mainMenu;
    private AnimationTimer animationTimer;
    private Label statusLabel;
    private Label telemetryLabel;
    private String actionNotice = "Walk to a shelf, pick up a book (E / SPACE), sit at a table (E), and read!";

    private boolean paused = true;
    private double lastMouseX;
    private double lastMouseY;
    private boolean draggingCamera = false;

    @Override
    public void start(Stage primaryStage) {
        boolean scene3dSupported = Platform.isSupported(ConditionalFeature.SCENE3D);
        boolean smokeTestMode = getParameters().getRaw().contains(SMOKE_TEST_ARG);

        libraryScene = new LibraryScene(configuration);
        SubScene subScene3D = libraryScene.getSubScene();

        VBox hudPanel = createHudOverlay(scene3dSupported);
        bookInfoPanel = new BookInformationPanel();
        bookInfoPanel.setOnCloseRequested(() -> libraryScene.getBookManager().clearSelection());
        bookInfoPanel.setOnPickupRequested(this::triggerPickupOrPlace);

        readingPanel = new ReadingPanel();
        readingPanel.setReadingController(libraryScene.getReadingController());
        readingPanel.setOnStandUpRequested(this::triggerInteract);
        readingPanel.setOnToggleSettings(() -> {
            syncSettingsPanel();
            settingsPanel.toggleVisible();
        });

        settingsPanel = new SettingsPanel();
        settingsPanel.setOnFontScaleChanged(scale -> libraryScene.getReadingController().setFontScale(scale));
        settingsPanel.setOnToggleDayNight(() -> {
            libraryScene.toggleDayNightMode();
            syncSettingsPanel();
            refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
        });
        settingsPanel.setOnToggleLowGraphics(() -> {
            libraryScene.toggleLowGraphicsMode();
            syncSettingsPanel();
            refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
        });

        mainMenu = new MainMenu();
        refreshMainMenuResumeInfo();
        mainMenu.setOnEnterOrResumeLibrary(() -> {
            paused = false;
            refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
        });
        mainMenu.setOnResumeBook(bookId -> {
            paused = false;
            if (libraryScene.resumeBookById(bookId)) {
                readingPanel.show();
                refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
            }
        });
        mainMenu.setOnOpenSettings(() -> {
            syncSettingsPanel();
            settingsPanel.toggleVisible();
        });
        mainMenu.setOnExit(primaryStage::close);

        if (smokeTestMode) {
            paused = false;
            mainMenu.hide();
        }

        libraryScene.getReadingController().setOnStateChanged(() -> readingPanel.refresh());
        libraryScene.getBookInteraction().setOnBookSelected(this::handleBookSelected);

        StackPane rootPane = new StackPane(
                subScene3D,
                hudPanel,
                bookInfoPanel.getRootNode(),
                readingPanel.getRootNode(),
                mainMenu.getRootNode(),
                settingsPanel.getRootNode()
        );
        StackPane.setAlignment(hudPanel, Pos.TOP_LEFT);
        StackPane.setMargin(hudPanel, new Insets(16));
        StackPane.setAlignment(bookInfoPanel.getRootNode(), Pos.TOP_RIGHT);
        StackPane.setMargin(bookInfoPanel.getRootNode(), new Insets(16));
        StackPane.setAlignment(readingPanel.getRootNode(), Pos.BOTTOM_CENTER);
        StackPane.setMargin(readingPanel.getRootNode(), new Insets(16));
        StackPane.setAlignment(settingsPanel.getRootNode(), Pos.CENTER_RIGHT);
        StackPane.setMargin(settingsPanel.getRootNode(), new Insets(16));

        subScene3D.widthProperty().bind(rootPane.widthProperty());
        subScene3D.heightProperty().bind(rootPane.heightProperty());

        Scene scene = new Scene(
                rootPane,
                Configuration.DEFAULT_WINDOW_WIDTH,
                Configuration.DEFAULT_WINDOW_HEIGHT
        );

        bindInputHandlers(scene);

        primaryStage.setTitle(Configuration.APP_TITLE);
        primaryStage.setMinWidth(Configuration.MIN_WINDOW_WIDTH);
        primaryStage.setMinHeight(Configuration.MIN_WINDOW_HEIGHT);
        primaryStage.setScene(scene);
        primaryStage.show();

        startMainLoop(smokeTestMode, primaryStage);

        System.out.println("Stage 12 Full System Integration initialized.");
    }

    private void refreshMainMenuResumeInfo() {
        Optional<ReadingProgressDAO.SavedProgress> recent = libraryScene.findMostRecentSavedProgress();
        if (recent.isPresent()) {
            Book book = libraryScene.findBookById(recent.get().bookId());
            mainMenu.setResumeTarget(book, recent.get());
        } else {
            mainMenu.setResumeTarget(null, null);
        }
    }

    private void togglePauseMenu() {
        paused = !paused;
        if (paused) {
            libraryScene.getCharacterController().clearMovementInputs();
            refreshMainMenuResumeInfo();
            mainMenu.showPause();
        } else {
            mainMenu.hide();
        }
        refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
    }

    private void syncSettingsPanel() {
        settingsPanel.syncState(
                libraryScene.getPageContentRenderer().getFontScale(),
                libraryScene.getLightingManager().isNightMode(),
                configuration.isLowGraphicsMode()
        );
    }

    private void handleBookSelected(Book book) {
        BoyCharacter boy = libraryScene.getBoyCharacter();
        boolean inRange = libraryScene.getBookInteraction().isWithinPickupRange(book, boy.getX(), boy.getZ());
        bookInfoPanel.showBook(book, inRange);
        refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
    }

    private void triggerInteract() {
        actionNotice = libraryScene.handleInteract();
        if (libraryScene.getBookManager().getSelectedBook() == null) {
            bookInfoPanel.hide();
        }
        refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
    }

    private void triggerPickupOrPlace() {
        actionNotice = libraryScene.handlePickupOrPlaceBook();
        if (libraryScene.getBookManager().getSelectedBook() == null) {
            bookInfoPanel.hide();
        }
        refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
    }

    private VBox createHudOverlay(boolean scene3dSupported) {
        Label titleLabel = new Label(Configuration.APP_TITLE);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLabel.setTextFill(Color.rgb(245, 240, 232));

        statusLabel = new Label();
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        statusLabel.setTextFill(Color.rgb(166, 224, 184));

        telemetryLabel = new Label();
        telemetryLabel.setFont(Font.font("Consolas", 11));
        telemetryLabel.setTextFill(Color.rgb(208, 218, 230));

        Label controlsLabel = new Label(
                "WASD Move | E Sit/Stand/Select | SPACE Pick/Open | Drag Swipe Pages | B Bookmark | V Cam | L Day/Night | ESC Menu"
        );
        controlsLabel.setFont(Font.font("Segoe UI", 11));
        controlsLabel.setTextFill(Color.rgb(225, 214, 190));

        refreshHudLabels(scene3dSupported);

        VBox panel = new VBox(5, titleLabel, statusLabel, telemetryLabel, controlsLabel);
        panel.setPadding(new Insets(12, 16, 12, 16));
        panel.setMaxWidth(820);
        panel.setMaxHeight(124);
        panel.setBackground(new Background(new BackgroundFill(
                Color.rgb(15, 19, 27, 0.78),
                new CornerRadii(10),
                Insets.EMPTY
        )));
        panel.setMouseTransparent(true);
        return panel;
    }

    private void bindInputHandlers(Scene scene) {
        scene.setOnKeyPressed(event -> {
            KeyCode code = event.getCode();
            activeKeys.add(code);

            if (code == KeyCode.ESCAPE) {
                togglePauseMenu();
            } else if (code == KeyCode.E && !paused) {
                triggerInteract();
            } else if (code == KeyCode.SPACE && !paused) {
                triggerPickupOrPlace();
            } else if (code == KeyCode.O && !paused) {
                actionNotice = libraryScene.openTableBook();
                refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
            } else if (code == KeyCode.RIGHT && !paused) {
                libraryScene.getReadingController().nextPage();
            } else if (code == KeyCode.LEFT && !paused) {
                libraryScene.getReadingController().previousPage();
            } else if (code == KeyCode.B && !paused && libraryScene.getReadingController().isReadingActive()) {
                libraryScene.getReadingController().toggleCurrentBookmark();
            } else if (code == KeyCode.L) {
                libraryScene.toggleDayNightMode();
                syncSettingsPanel();
                refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
            } else if (code == KeyCode.G) {
                libraryScene.toggleLowGraphicsMode();
                syncSettingsPanel();
                refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
            } else if (code == KeyCode.V && !paused) {
                libraryScene.getCameraController().toggleFollowOrFree();
                refreshHudLabels(Platform.isSupported(ConditionalFeature.SCENE3D));
            }
        });

        scene.setOnKeyReleased(event -> activeKeys.remove(event.getCode()));

        scene.setOnMousePressed(event -> {
            if (paused
                    || libraryScene.getCameraController().getMode() == CameraController.Mode.BOOK_FOCUS
                    || libraryScene.getReadingGestureHandler().isGestureActive()) {
                draggingCamera = false;
                return;
            }
            if (event.getButton() == MouseButton.PRIMARY || event.getButton() == MouseButton.SECONDARY) {
                draggingCamera = true;
                lastMouseX = event.getSceneX();
                lastMouseY = event.getSceneY();
            }
        });

        scene.setOnMouseReleased(event -> draggingCamera = false);

        scene.setOnMouseDragged(event -> {
            if (!draggingCamera
                    || paused
                    || libraryScene.getCameraController().getMode() == CameraController.Mode.BOOK_FOCUS) {
                return;
            }
            double dx = event.getSceneX() - lastMouseX;
            double dy = event.getSceneY() - lastMouseY;
            lastMouseX = event.getSceneX();
            lastMouseY = event.getSceneY();
            libraryScene.getCameraController().rotateBy(dx * 0.25, dy * 0.20);
        });

        scene.setOnScroll(event -> {
            if (!paused) {
                double zoomDelta = event.getDeltaY() * 0.9;
                libraryScene.getCameraController().zoomForward(zoomDelta);
            }
        });
    }

    private void startMainLoop(boolean smokeTestMode, Stage primaryStage) {
        final long startNanos = System.nanoTime();
        animationTimer = new AnimationTimer() {
            private long lastNanos = 0L;

            @Override
            public void handle(long now) {
                if (lastNanos == 0L) {
                    lastNanos = now;
                    return;
                }
                double deltaSeconds = Math.min(0.05, (now - lastNanos) / 1_000_000_000.0);
                lastNanos = now;

                if (!paused) {
                    processInputs(deltaSeconds);
                    libraryScene.update(deltaSeconds);
                    refreshContextualPrompts();
                }
                updateTelemetry();

                if (smokeTestMode && (now - startNanos) > 900_000_000L) {
                    stop();
                    Platform.runLater(primaryStage::close);
                }
            }
        };
        animationTimer.start();
    }

    private void refreshContextualPrompts() {
        Book selected = libraryScene.getBookManager().getSelectedBook();
        BoyCharacter boy = libraryScene.getBoyCharacter();
        if (selected != null && bookInfoPanel.isShowing()) {
            boolean inRange = libraryScene.getBookInteraction().isWithinPickupRange(selected, boy.getX(), boy.getZ());
            bookInfoPanel.showBook(selected, inRange);
        }

        boolean showCompanion = libraryScene.getSitPhase() == LibraryScene.SitTransitionPhase.SEATED
                && libraryScene.getReadingController().isReadingActive()
                && libraryScene.getCameraController().getMode() == CameraController.Mode.BOOK_FOCUS;
        if (showCompanion && !readingPanel.isShowing()) {
            readingPanel.show();
        } else if (!showCompanion && readingPanel.isShowing()) {
            readingPanel.hide();
            settingsPanel.hide();
        } else if (showCompanion) {
            readingPanel.refreshTimerOnly();
        }

        if (libraryScene.getSitPhase() == LibraryScene.SitTransitionPhase.SEATED) {
            Book tableBook = libraryScene.getBookManager().getTableBook();
            Book3DModel openModel = libraryScene.getActiveOpenBookModel();
            if (tableBook != null && openModel != null && openModel.isFullyOpen()) {
                int leftPage = libraryScene.getCurrentLeftSpreadPage();
                int rightPage = leftPage + 1;
                PageTurnState turnState = openModel.getPageTurnController().getState();
                actionNotice = String.format(
                        "Reading \"%s\" (Pages %d-%d / %d) [%s] — Drag page corner to curl & swipe!",
                        tableBook.getTitle(), leftPage, rightPage, tableBook.getPageCount(), turnState
                );
            } else if (tableBook != null) {
                actionNotice = "Seated with \"" + tableBook.getTitle() + "\" — Press SPACE or O to open, E to stand.";
            } else {
                actionNotice = "Seated at " + libraryScene.getActiveTableStation().tableLabel() + " — Press E to stand.";
            }
            return;
        }

        LibraryEnvironment.ReadingStation nearTable = libraryScene.getEnvironment()
                .findNearestReadingStation(boy.getX(), boy.getZ(), BookInteraction.TABLE_INTERACTION_RANGE + 30.0);
        Book carried = libraryScene.getBookManager().getCarriedBook();
        if (nearTable != null && libraryScene.getSitPhase() == LibraryScene.SitTransitionPhase.NONE) {
            actionNotice = (carried != null)
                    ? "Near " + nearTable.tableLabel() + " — Press E to sit & open book."
                    : "Near " + nearTable.tableLabel() + " — Press E to pull out chair and sit.";
        } else if (carried != null && libraryScene.getSitPhase() == LibraryScene.SitTransitionPhase.NONE) {
            actionNotice = "Carrying \"" + carried.getTitle() + "\" — walk to a reading table.";
        }
    }

    private void processInputs(double deltaSeconds) {
        CameraController cam = libraryScene.getCameraController();
        CharacterController controller = libraryScene.getCharacterController();

        if (cam.getMode() == CameraController.Mode.FOLLOW_TARGET) {
            boolean allowMove = libraryScene.getSitPhase() == LibraryScene.SitTransitionPhase.NONE;
            if (allowMove) {
                controller.setMovementInputs(
                        activeKeys.contains(KeyCode.W),
                        activeKeys.contains(KeyCode.S),
                        activeKeys.contains(KeyCode.A),
                        activeKeys.contains(KeyCode.D)
                );
            } else {
                controller.clearMovementInputs();
            }
        } else {
            controller.clearMovementInputs();
            if (cam.getMode() == CameraController.Mode.FREE_EXPLORE) {
                double speed = 340.0 * deltaSeconds;
                double forward = (activeKeys.contains(KeyCode.W) ? speed : 0.0)
                        - (activeKeys.contains(KeyCode.S) ? speed : 0.0);
                double strafe = (activeKeys.contains(KeyCode.D) ? speed : 0.0)
                        - (activeKeys.contains(KeyCode.A) ? speed : 0.0);
                double vertical = (activeKeys.contains(KeyCode.Q) ? -speed * 0.7 : 0.0)
                        + (activeKeys.contains(KeyCode.Z) ? speed * 0.7 : 0.0);
                if (forward != 0.0 || strafe != 0.0 || vertical != 0.0) {
                    cam.moveLocal(forward, strafe, vertical);
                }
            }
        }
    }

    private void refreshHudLabels(boolean scene3dSupported) {
        String lightMode = libraryScene.getLightingManager().isNightMode() ? "NIGHT" : "DAY";
        String camMode = libraryScene.getCameraController().getMode().name();
        Book carried = libraryScene.getBookManager().getCarriedBook();
        String carryLabel = (carried != null) ? carried.getTitle() : "None";
        String pauseTag = paused ? " | PAUSED" : "";

        statusLabel.setText(String.format(
                "3D: %s | Cam: %s | Light: %s | Carrying: %s%s",
                scene3dSupported ? "OK" : "OFF",
                camMode,
                lightMode,
                carryLabel,
                pauseTag
        ));
    }

    private void updateTelemetry() {
        BoyCharacter boy = libraryScene.getBoyCharacter();
        telemetryLabel.setText(String.format(
                "State: %-9s | Pos (%.0f, %.0f) | %s",
                libraryScene.getCharacterController().getState(),
                boy.getX(), boy.getZ(),
                actionNotice
        ));
    }

    @Override
    public void stop() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
        if (libraryScene != null) {
            libraryScene.shutdown();
        }
    }
}
