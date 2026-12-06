package com.arlibrary.scene;

import com.arlibrary.books.BookManager;
import com.arlibrary.books.BookShelf;
import com.arlibrary.utils.AssetManager;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Builds the 3D library hall: wooden parquet floor, plaster walls with wainscoting,
 * framed sunlit windows, coffered ceiling with pendant lights,
 * nine interactive {@link BookShelf} units stocked with cataloged books,
 * central reading tables with desk lamps and chairs, and library decorations.
 */
public final class LibraryEnvironment {

    public static final double ROOM_WIDTH = 1400.0;
    public static final double ROOM_DEPTH = 1600.0;
    public static final double WALL_HEIGHT = 420.0;
    public static final double HALF_WIDTH = ROOM_WIDTH / 2.0;
    public static final double HALF_DEPTH = ROOM_DEPTH / 2.0;

    /**
     * Axis-aligned floor-plane obstacle footprint used for navigation and collision checks.
     */
    public record ObstacleBounds(String label, double minX, double maxX, double minZ, double maxZ) {
        public boolean contains(double x, double z, double padding) {
            return x >= minX - padding && x <= maxX + padding
                    && z >= minZ - padding && z <= maxZ + padding;
        }
    }

    /**
     * Metadata for a single pull-out reading chair attached to a {@link ReadingStation}.
     */
    public record ChairSlot(
            String chairLabel,
            Group chairGroup,
            double restX,
            double restZ,
            double outwardSignX,
            double facingYawDegrees
    ) {
        public double distanceTo(double x, double z) {
            return Math.hypot(restX - x, restZ - z);
        }
    }

    /**
     * Metadata and 3D anchor for a reading table station and its paired chairs.
     */
    public record ReadingStation(
            String tableLabel,
            double tableX,
            double tableZ,
            double tableTopY,
            Group tableBookAnchor,
            ChairSlot leftChair,
            ChairSlot rightChair
    ) {
        public double distanceTo(double x, double z) {
            return Math.hypot(tableX - x, tableZ - z);
        }

        public ChairSlot nearestChair(double x, double z) {
            return (leftChair.distanceTo(x, z) <= rightChair.distanceTo(x, z)) ? leftChair : rightChair;
        }
    }

    private final Group rootGroup = new Group();
    private final AssetManager assetManager;
    private final LightingManager lightingManager;
    private final BookManager bookManager;
    private final List<ObstacleBounds> obstacles = new ArrayList<>();
    private final List<Box> windowSkyPanels = new ArrayList<>();
    private final List<Group> readingTableGroups = new ArrayList<>();
    private final List<Group> chairGroups = new ArrayList<>();
    private final List<ReadingStation> readingStations = new ArrayList<>();

    public LibraryEnvironment(AssetManager assetManager, LightingManager lightingManager) {
        this(assetManager, lightingManager, new BookManager());
    }

    public LibraryEnvironment(
            AssetManager assetManager,
            LightingManager lightingManager,
            BookManager bookManager
    ) {
        this.assetManager = assetManager;
        this.lightingManager = lightingManager;
        this.bookManager = bookManager;
        buildEnvironment();
    }

    public Group getRootGroup() {
        return rootGroup;
    }

    public BookManager getBookManager() {
        return bookManager;
    }

    public List<ObstacleBounds> getObstacles() {
        return Collections.unmodifiableList(obstacles);
    }

    public int getBookCount() {
        return bookManager.getAllBooks().size();
    }

    public int getBookshelfCount() {
        return bookManager.getShelves().size();
    }

    public List<Group> getReadingTableGroups() {
        return Collections.unmodifiableList(readingTableGroups);
    }

    public List<Group> getChairGroups() {
        return Collections.unmodifiableList(chairGroups);
    }

    public List<ReadingStation> getReadingStations() {
        return Collections.unmodifiableList(readingStations);
    }

    public ReadingStation findNearestReadingStation(double x, double z, double maxDistance) {
        ReadingStation best = null;
        double bestDist = maxDistance;
        for (ReadingStation station : readingStations) {
            double d = station.distanceTo(x, z);
            if (d <= bestDist) {
                bestDist = d;
                best = station;
            }
        }
        return best;
    }

    public void updateAtmosphere(boolean nightMode) {
        PhongMaterial skyMat = assetManager.getWindowSkyMaterial(nightMode);
        for (Box skyPanel : windowSkyPanels) {
            skyPanel.setMaterial(skyMat);
        }
    }

    private void buildEnvironment() {
        buildFloorAndRug();
        buildWallsAndEntrance();
        buildCeilingAndLights();
        buildWindows();
        buildBookshelves();
        buildReadingTablesAndChairs();
        buildDecorations();
        updateAtmosphere(lightingManager.isNightMode());
    }

    private void buildFloorAndRug() {
        Box floor = new Box(ROOM_WIDTH, 12, ROOM_DEPTH);
        floor.setTranslateY(6);
        floor.setMaterial(assetManager.getFloorWoodMaterial());

        Box rug = new Box(460, 1.5, 680);
        rug.setTranslateX(0);
        rug.setTranslateY(-0.75);
        rug.setTranslateZ(100);
        rug.setMaterial(assetManager.getRugMaterial());

        rootGroup.getChildren().addAll(floor, rug);
    }

    private void buildWallsAndEntrance() {
        PhongMaterial wallMat = assetManager.getWallPlasterMaterial();
        PhongMaterial trimMat = assetManager.getMahoganyMaterial();
        double thickness = 20.0;

        Box northWall = new Box(ROOM_WIDTH + thickness * 2, WALL_HEIGHT, thickness);
        northWall.setTranslateY(-WALL_HEIGHT / 2.0);
        northWall.setTranslateZ(HALF_DEPTH + thickness / 2.0);
        northWall.setMaterial(wallMat);

        Box northTrim = new Box(ROOM_WIDTH, 70, 6);
        northTrim.setTranslateY(-35);
        northTrim.setTranslateZ(HALF_DEPTH - 3);
        northTrim.setMaterial(trimMat);

        Box westWall = new Box(thickness, WALL_HEIGHT, ROOM_DEPTH);
        westWall.setTranslateX(-HALF_WIDTH - thickness / 2.0);
        westWall.setTranslateY(-WALL_HEIGHT / 2.0);
        westWall.setMaterial(wallMat);

        Box westTrim = new Box(6, 70, ROOM_DEPTH);
        westTrim.setTranslateX(-HALF_WIDTH + 3);
        westTrim.setTranslateY(-35);
        westTrim.setMaterial(trimMat);

        Box eastWall = new Box(thickness, WALL_HEIGHT, ROOM_DEPTH);
        eastWall.setTranslateX(HALF_WIDTH + thickness / 2.0);
        eastWall.setTranslateY(-WALL_HEIGHT / 2.0);
        eastWall.setMaterial(wallMat);

        Box eastTrim = new Box(6, 70, ROOM_DEPTH);
        eastTrim.setTranslateX(HALF_WIDTH - 3);
        eastTrim.setTranslateY(-35);
        eastTrim.setMaterial(trimMat);

        double doorWidth = 220.0;
        double doorHeight = 270.0;
        double sideSegmentWidth = (ROOM_WIDTH - doorWidth) / 2.0;

        Box southLeft = new Box(sideSegmentWidth, WALL_HEIGHT, thickness);
        southLeft.setTranslateX(-doorWidth / 2.0 - sideSegmentWidth / 2.0);
        southLeft.setTranslateY(-WALL_HEIGHT / 2.0);
        southLeft.setTranslateZ(-HALF_DEPTH - thickness / 2.0);
        southLeft.setMaterial(wallMat);

        Box southRight = new Box(sideSegmentWidth, WALL_HEIGHT, thickness);
        southRight.setTranslateX(doorWidth / 2.0 + sideSegmentWidth / 2.0);
        southRight.setTranslateY(-WALL_HEIGHT / 2.0);
        southRight.setTranslateZ(-HALF_DEPTH - thickness / 2.0);
        southRight.setMaterial(wallMat);

        Box southHeader = new Box(doorWidth, WALL_HEIGHT - doorHeight, thickness);
        southHeader.setTranslateY(-doorHeight - (WALL_HEIGHT - doorHeight) / 2.0);
        southHeader.setTranslateZ(-HALF_DEPTH - thickness / 2.0);
        southHeader.setMaterial(wallMat);

        Box leftJamb = new Box(14, doorHeight, 26);
        leftJamb.setTranslateX(-doorWidth / 2.0);
        leftJamb.setTranslateY(-doorHeight / 2.0);
        leftJamb.setTranslateZ(-HALF_DEPTH);
        leftJamb.setMaterial(trimMat);

        Box rightJamb = new Box(14, doorHeight, 26);
        rightJamb.setTranslateX(doorWidth / 2.0);
        rightJamb.setTranslateY(-doorHeight / 2.0);
        rightJamb.setTranslateZ(-HALF_DEPTH);
        rightJamb.setMaterial(trimMat);

        Box topLintel = new Box(doorWidth + 28, 16, 26);
        topLintel.setTranslateY(-doorHeight);
        topLintel.setTranslateZ(-HALF_DEPTH);
        topLintel.setMaterial(trimMat);

        rootGroup.getChildren().addAll(
                northWall, northTrim,
                westWall, westTrim,
                eastWall, eastTrim,
                southLeft, southRight, southHeader,
                leftJamb, rightJamb, topLintel
        );
    }

    private void buildCeilingAndLights() {
        Box ceiling = new Box(ROOM_WIDTH + 40, 14, ROOM_DEPTH + 40);
        ceiling.setTranslateY(-WALL_HEIGHT - 7);
        ceiling.setMaterial(assetManager.getCeilingMaterial());
        rootGroup.getChildren().add(ceiling);

        PhongMaterial beamMat = assetManager.getMahoganyMaterial();
        for (double z = -600; z <= 600; z += 300) {
            Box beam = new Box(ROOM_WIDTH, 18, 22);
            beam.setTranslateY(-WALL_HEIGHT + 9);
            beam.setTranslateZ(z);
            beam.setMaterial(beamMat);
            rootGroup.getChildren().add(beam);
        }

        double[] lightX = {-320, 320};
        double[] lightZ = {-420, 40, 460};
        for (double x : lightX) {
            for (double z : lightZ) {
                buildPendantLamp(x, z);
            }
        }
    }

    private void buildPendantLamp(double x, double z) {
        Group lampGroup = new Group();
        lampGroup.setTranslateX(x);
        lampGroup.setTranslateZ(z);

        Cylinder rod = new Cylinder(2.5, 76);
        rod.setTranslateY(-WALL_HEIGHT + 38);
        rod.setMaterial(assetManager.getBrassMaterial());

        Cylinder shade = new Cylinder(26, 18);
        shade.setTranslateY(-WALL_HEIGHT + 80);
        shade.setMaterial(assetManager.getBrassMaterial());

        Sphere bulb = new Sphere(12);
        bulb.setTranslateY(-WALL_HEIGHT + 92);
        bulb.setMaterial(assetManager.getLampGlowMaterial(true));

        lampGroup.getChildren().addAll(rod, shade, bulb);
        rootGroup.getChildren().add(lampGroup);

        lightingManager.addCeilingLight(x, -WALL_HEIGHT + 110, z, bulb);
    }

    private void buildWindows() {
        double[] windowZ = {-380, 0, 380};
        for (double z : windowZ) {
            buildWallWindow(-HALF_WIDTH + 2, z, true);
            buildWallWindow(HALF_WIDTH - 2, z, false);
        }
    }

    private void buildWallWindow(double wallX, double z, boolean westSide) {
        Group winGroup = new Group();
        winGroup.setTranslateX(wallX);
        winGroup.setTranslateY(-225);
        winGroup.setTranslateZ(z);

        double sign = westSide ? 1.0 : -1.0;

        Box skyPanel = new Box(2, 170, 130);
        skyPanel.setTranslateX(-sign * 2.0);
        windowSkyPanels.add(skyPanel);

        Box glassPane = new Box(2, 166, 126);
        glassPane.setTranslateX(sign * 2.0);
        glassPane.setMaterial(assetManager.getWindowGlassMaterial());

        PhongMaterial frameMat = assetManager.getMahoganyMaterial();
        Box topFrame = new Box(10, 10, 142);
        topFrame.setTranslateY(-85);
        topFrame.setMaterial(frameMat);

        Box bottomSill = new Box(16, 12, 150);
        bottomSill.setTranslateY(86);
        bottomSill.setMaterial(frameMat);

        Box leftPost = new Box(10, 172, 10);
        leftPost.setTranslateZ(-66);
        leftPost.setMaterial(frameMat);

        Box rightPost = new Box(10, 172, 10);
        rightPost.setTranslateZ(66);
        rightPost.setMaterial(frameMat);

        Box centerMullionV = new Box(8, 166, 5);
        centerMullionV.setMaterial(frameMat);

        Box centerMullionH = new Box(8, 5, 128);
        centerMullionH.setMaterial(frameMat);

        winGroup.getChildren().addAll(
                skyPanel, glassPane, topFrame, bottomSill,
                leftPost, rightPost, centerMullionV, centerMullionH
        );
        rootGroup.getChildren().add(winGroup);

        lightingManager.addWindowSunlight(wallX + sign * 80, -210, z);
    }

    private void buildBookshelves() {
        Random random = new Random(2026L);

        addShelf("Shelf-W1", -560, -380, 90, random);
        addShelf("Shelf-W2", -560, 0, 90, random);
        addShelf("Shelf-W3", -560, 380, 90, random);

        addShelf("Shelf-E1", 560, -380, -90, random);
        addShelf("Shelf-E2", 560, 0, -90, random);
        addShelf("Shelf-E3", 560, 380, -90, random);

        addShelf("Shelf-N1", -340, 725, 180, random);
        addShelf("Shelf-N2", 0, 725, 180, random);
        addShelf("Shelf-N3", 340, 725, 180, random);
    }

    private void addShelf(String label, double x, double z, double rotationY, Random random) {
        BookShelf shelf = new BookShelf(
                label,
                x,
                z,
                rotationY,
                assetManager,
                random,
                idx -> bookManager.createCatalogBook(random)
        );
        bookManager.registerShelf(shelf);
        rootGroup.getChildren().add(shelf.getRootGroup());

        boolean rotatedSideways = Math.abs(Math.abs(rotationY) - 90.0) < 1.0;
        double halfExtentX = (rotatedSideways ? BookShelf.SHELF_DEPTH : BookShelf.SHELF_WIDTH) / 2.0;
        double halfExtentZ = (rotatedSideways ? BookShelf.SHELF_WIDTH : BookShelf.SHELF_DEPTH) / 2.0;
        obstacles.add(new ObstacleBounds(label, x - halfExtentX, x + halfExtentX, z - halfExtentZ, z + halfExtentZ));
    }

    private void buildReadingTablesAndChairs() {
        buildReadingStation("Table-1", 0, -80);
        buildReadingStation("Table-2", 0, 280);
    }

    private void buildReadingStation(String tableLabel, double x, double z) {
        double tableWidth = 220.0;
        double tableDepth = 120.0;
        double tableHeight = 76.0;
        double tabletopSurfaceY = -tableHeight - 4.0;

        Group tableGroup = new Group();
        tableGroup.setTranslateX(x);
        tableGroup.setTranslateZ(z);

        PhongMaterial oak = assetManager.getOakWoodMaterial();

        Box tabletop = new Box(tableWidth, 8, tableDepth);
        tabletop.setTranslateY(-tableHeight);
        tabletop.setMaterial(oak);

        Box apron = new Box(tableWidth - 26, 12, tableDepth - 26);
        apron.setTranslateY(-tableHeight + 10);
        apron.setMaterial(oak);

        tableGroup.getChildren().addAll(tabletop, apron);

        double legOffsetX = tableWidth / 2.0 - 16;
        double legOffsetZ = tableDepth / 2.0 - 16;
        double[][] legCoords = {
                {-legOffsetX, -legOffsetZ},
                {legOffsetX, -legOffsetZ},
                {-legOffsetX, legOffsetZ},
                {legOffsetX, legOffsetZ}
        };
        for (double[] lc : legCoords) {
            Box leg = new Box(10, tableHeight - 4, 10);
            leg.setTranslateX(lc[0]);
            leg.setTranslateY(-(tableHeight - 4) / 2.0);
            leg.setTranslateZ(lc[1]);
            leg.setMaterial(oak);
            tableGroup.getChildren().add(leg);
        }

        Group deskLamp = buildDeskLamp();
        deskLamp.setTranslateX(-62);
        deskLamp.setTranslateY(tabletopSurfaceY);
        deskLamp.setTranslateZ(24);
        tableGroup.getChildren().add(deskLamp);

        Group tableBookAnchor = new Group();
        tableBookAnchor.setTranslateX(0);
        tableBookAnchor.setTranslateY(tabletopSurfaceY);
        tableBookAnchor.setTranslateZ(0);
        tableGroup.getChildren().add(tableBookAnchor);

        rootGroup.getChildren().add(tableGroup);
        readingTableGroups.add(tableGroup);

        obstacles.add(new ObstacleBounds(
                tableLabel,
                x - tableWidth / 2.0,
                x + tableWidth / 2.0,
                z - tableDepth / 2.0,
                z + tableDepth / 2.0
        ));

        double leftChairX = x - tableWidth / 2.0 - 34;
        double rightChairX = x + tableWidth / 2.0 + 34;
        String leftLabel = tableLabel + "-Chair-L";
        String rightLabel = tableLabel + "-Chair-R";
        Group leftChair = buildChair(leftLabel, leftChairX, z, 90);
        Group rightChair = buildChair(rightLabel, rightChairX, z, -90);

        readingStations.add(new ReadingStation(
                tableLabel,
                x,
                z,
                tabletopSurfaceY,
                tableBookAnchor,
                new ChairSlot(leftLabel, leftChair, leftChairX, z, -1.0, 90.0),
                new ChairSlot(rightLabel, rightChair, rightChairX, z, 1.0, -90.0)
        ));
    }

    private Group buildDeskLamp() {
        Group lamp = new Group();
        PhongMaterial brass = assetManager.getBrassMaterial();

        Cylinder base = new Cylinder(12, 4);
        base.setTranslateY(-2);
        base.setMaterial(brass);

        Cylinder stem = new Cylinder(2.5, 34);
        stem.setTranslateY(-19);
        stem.setMaterial(brass);

        Cylinder shade = new Cylinder(14, 12);
        shade.setTranslateX(6);
        shade.setTranslateY(-36);
        shade.setMaterial(new PhongMaterial(Color.rgb(34, 96, 62)));

        lamp.getChildren().addAll(base, stem, shade);
        return lamp;
    }

    private Group buildChair(String label, double x, double z, double rotationY) {
        Group chair = new Group();
        chair.setTranslateX(x);
        chair.setTranslateZ(z);
        chair.getTransforms().add(new Rotate(rotationY, Rotate.Y_AXIS));

        PhongMaterial oak = assetManager.getOakWoodMaterial();
        double seatY = -46.0;
        double seatSize = 44.0;

        Box seat = new Box(seatSize, 6, seatSize);
        seat.setTranslateY(seatY);
        seat.setMaterial(oak);

        Box backrest = new Box(seatSize, 48, 6);
        backrest.setTranslateY(seatY - 26);
        backrest.setTranslateZ(-seatSize / 2.0 + 3);
        backrest.setMaterial(oak);

        chair.getChildren().addAll(seat, backrest);

        double legOffset = seatSize / 2.0 - 5;
        double[][] legs = {
                {-legOffset, -legOffset},
                {legOffset, -legOffset},
                {-legOffset, legOffset},
                {legOffset, legOffset}
        };
        for (double[] lc : legs) {
            Box leg = new Box(6, -seatY, 6);
            leg.setTranslateX(lc[0]);
            leg.setTranslateY(seatY / 2.0);
            leg.setTranslateZ(lc[1]);
            leg.setMaterial(oak);
            chair.getChildren().add(leg);
        }

        rootGroup.getChildren().add(chair);
        chairGroups.add(chair);

        obstacles.add(new ObstacleBounds(label, x - 24, x + 24, z - 24, z + 24));
        return chair;
    }

    private void buildDecorations() {
        Group desk = new Group();
        desk.setTranslateX(-340);
        desk.setTranslateZ(-560);

        PhongMaterial mahogany = assetManager.getMahoganyMaterial();
        Box counterBody = new Box(180, 96, 64);
        counterBody.setTranslateY(-48);
        counterBody.setMaterial(mahogany);

        Box counterTop = new Box(192, 8, 74);
        counterTop.setTranslateY(-98);
        counterTop.setMaterial(assetManager.getOakWoodMaterial());

        desk.getChildren().addAll(counterBody, counterTop);
        rootGroup.getChildren().add(desk);
        obstacles.add(new ObstacleBounds("Checkout-Desk", -436, -244, -597, -523));

        Group globeStand = new Group();
        globeStand.setTranslateX(340);
        globeStand.setTranslateZ(-540);

        Cylinder pedestal = new Cylinder(18, 92);
        pedestal.setTranslateY(-46);
        pedestal.setMaterial(mahogany);

        Sphere globe = new Sphere(26);
        globe.setTranslateY(-122);
        globe.setMaterial(new PhongMaterial(Color.rgb(68, 122, 168)));

        Cylinder ring = new Cylinder(30, 3);
        ring.setTranslateY(-122);
        ring.getTransforms().add(new Rotate(23, Rotate.Z_AXIS));
        ring.setMaterial(assetManager.getBrassMaterial());

        globeStand.getChildren().addAll(pedestal, globe, ring);
        rootGroup.getChildren().add(globeStand);
        obstacles.add(new ObstacleBounds("Globe-Stand", 312, 368, -568, -512));

        buildPottedPlant("Plant-NW", -620, 690);
        buildPottedPlant("Plant-NE", 620, 690);
        buildPottedPlant("Plant-SW", -620, -690);
        buildPottedPlant("Plant-SE", 620, -690);
    }

    private void buildPottedPlant(String label, double x, double z) {
        Group plant = new Group();
        plant.setTranslateX(x);
        plant.setTranslateZ(z);

        Cylinder pot = new Cylinder(22, 42);
        pot.setTranslateY(-21);
        pot.setMaterial(assetManager.getCeramicMaterial());

        Sphere foliageMain = new Sphere(32);
        foliageMain.setTranslateY(-68);
        foliageMain.setMaterial(assetManager.getFoliageMaterial());

        Sphere foliageTop = new Sphere(22);
        foliageTop.setTranslateY(-96);
        foliageTop.setMaterial(assetManager.getFoliageMaterial());

        plant.getChildren().addAll(pot, foliageMain, foliageTop);
        rootGroup.getChildren().add(plant);
        obstacles.add(new ObstacleBounds(label, x - 26, x + 26, z - 26, z + 26));
    }
}
