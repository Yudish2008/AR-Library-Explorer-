package com.arlibrary.pageengine;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates per-frame updates for registered {@link PageTurnController} instances
 * inside the application's animation loop.
 */
public final class PageAnimationManager {

    private final List<PageTurnController> controllers = new ArrayList<>();

    public void registerController(PageTurnController controller) {
        if (controller != null && !controllers.contains(controller)) {
            controllers.add(controller);
        }
    }

    public void unregisterController(PageTurnController controller) {
        controllers.remove(controller);
    }

    public void clear() {
        controllers.clear();
    }

    public boolean hasActiveTurn() {
        for (PageTurnController controller : controllers) {
            if (controller.isBusy()) {
                return true;
            }
        }
        return false;
    }

    public void update(double deltaSeconds) {
        for (int i = 0; i < controllers.size(); i++) {
            controllers.get(i).update(deltaSeconds);
        }
    }
}
