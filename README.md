# AR Library Explorer & Reading Companion

A **100% Pure-Java & JavaFX 3D** interactive library simulation and reading companion featuring an articulated 3D boy character, 9 mahogany bookshelves stocked with 721 selectable books, reading tables with chair pull-out animations, a custom `TriangleMesh` 3D page-curl physics engine, and SQLite JDBC reading progress persistence.

> **Source Repository:** [github.com/Yudish2008/AR-Library-Explorer-](https://github.com/Yudish2008/AR-Library-Explorer-)

---

## Core Experience

1. **Enter the 3D Library**: The boy walks through the south library doorway into an oak-floored reading hall with sunlit framed windows, ceiling pendant lights, checkout counter, globe pedestal, and potted plants.
2. **Explore & Select Books**: Walk across the aisles (`WASD` + `Mouse Drag` camera orbit), click any book on the 9 bookshelves (or press `E` nearby) to highlight it and inspect its title, author, category, cover design, and page count.
3. **Pick Up & Carry**: Press `SPACE` to animate picking up the selected volume into the boy's hands and carry it to a central reading table.
4. **Pull Out Chair, Sit & Open Book**: Press `E` near a reading table to pull out the chair, sit down, place the book on the oak tabletop, open the articulated 3D hardcover book, and focus the camera onto the spread.
5. **Realistic 3D Page Turning**: Grab and drag the **top-right**, **bottom-right**, or **left** page corner to lift, bend, curl around the center spine, inspect the reverse face, and release to settle with spring-damper gravity physics.
6. **Reading Companion & Resume**: Jump across chapters, toggle bookmarks with visual page ribbons, adjust font size, switch Day/Night mode, track active reading time, and resume right where you left off after restarting via SQLite JDBC.

---

## Pure-Java Architecture

All application source files (`41` main classes + `12` test suites) live under `src/main/java/com/arlibrary/`:

- `app` — `Main`, `LibraryApplication`
- `scene` — `LibraryScene`, `LibraryEnvironment`, `CameraController`, `LightingManager`
- `character` — `BoyCharacter`, `CharacterController`, `CharacterAnimation`, `CharacterState`
- `books` — `Book`, `BookManager`, `BookShelf`, `BookInteraction`
- `book3d` — `Book3DModel`, `BookCover`, `BookSpine`, `BookPage`
- `pageengine` — `PageMesh`, `PageDeformer`, `PageCurlPhysics`, `PageTurnController`, `PageAnimationManager`, `PageTextureManager`, `ReadingGestureHandler`, `PageTurnState`
- `reading` — `ReadingController`, `PageContentRenderer`, `BookmarkManager`, `ReadingProgressManager`
- `database` — `DatabaseConnection`, `BookDAO`, `ReadingProgressDAO`, `BookmarkDAO`
- `ui` — `MainMenu`, `ReadingPanel`, `SettingsPanel`, `BookInformationPanel`
- `utils` — `AssetManager`, `CollisionDetector`, `Configuration`

---

## Tech Stack

- **Language:** Java 21 (pure Java only — no HTML, CSS, JavaScript, Python, or external engines)
- **3D & UI:** JavaFX 21 (`SubScene`, `PerspectiveCamera`, `TriangleMesh`, `PhongMaterial`, `AnimationTimer`, `Canvas`)
- **Database:** SQLite via `org.xerial:sqlite-jdbc` (`3.47.2.0`) on a background Java worker thread
- **Build & Test:** Apache Maven, JUnit 5 (`24/24` tests passing), Maven Shade Plugin

---

## Download, Build & Run (Windows 11)

### Option A: Run from Source with Maven
```powershell
git clone https://github.com/Yudish2008/AR-Library-Explorer-.git
cd AR-Library-Explorer-
mvn javafx:run
```

### Option B: Build & Run the Packaged Windows JAR
```powershell
mvn clean package
java -jar target/ar-library-explorer-1.0.0-SNAPSHOT.jar
```

### Option C: Build & Run with Docker (X11 / WSLg Display)
```powershell
docker build -t ar-library-explorer .

# Windows 11 with Docker Desktop (WSLg) or Linux X11:
docker run --rm -e DISPLAY=$DISPLAY -v /tmp/.X11-unix:/tmp/.X11-unix -v arlibrary-data:/root/.arlibrary3d ar-library-explorer

# Headless 3D smoke verification inside Xvfb:
docker run --rm --entrypoint xvfb-run ar-library-explorer -a -s "-screen 0 1280x800x24" java "-Dprism.order=es2,sw" "-Dprism.forceGPU=true" -jar /app/ar-library-explorer.jar --smoke-test
```

*(If you publish `target/ar-library-explorer-1.0.0-SNAPSHOT.jar` under [GitHub Releases](https://github.com/Yudish2008/AR-Library-Explorer-/releases), visitors can download and launch it directly with `java -jar` on Java 21+.)*

---

## Controls

| Input | Action |
| :--- | :--- |
| `W` `A` `S` `D` | Move boy character (or fly in Free-Explore mode) |
| **Mouse Drag** / **Scroll** | Orbit camera / zoom |
| **Click Book** / `E` | Select nearby book, pull out chair & sit, or stand up |
| `SPACE` | Pick up book, place on reading table, or open book |
| **Drag Page Corner** | Grab, bend, curl, and swipe 3D pages forward or backward |
| `Left` / `Right` Arrows | Secondary animated 3D page turn |
| `B` | Toggle bookmark on current spread |
| `V` | Toggle camera mode (`FOLLOW_TARGET` / `FREE_EXPLORE` / `BOOK_FOCUS`) |
| `L` | Toggle Day / Night lighting & reading theme |
| `G` | Toggle Low-Graphics performance mode |
| `ESC` | Open / close Pause Menu |
