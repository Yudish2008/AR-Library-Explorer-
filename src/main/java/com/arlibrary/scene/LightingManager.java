package com.arlibrary.scene;

import com.arlibrary.utils.AssetManager;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;
import javafx.scene.shape.Sphere;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages ambient, ceiling pendant, and daylight window lighting inside the 3D library.
 * Supports Day/Night ambience switching and Low-Graphics mode light reduction.
 */
public final class LightingManager {

    private final Group lightingGroup = new Group();
    private final AmbientLight ambientLight = new AmbientLight();
    private final List<PointLight> ceilingLights = new ArrayList<>();
    private final List<PointLight> windowLights = new ArrayList<>();
    private final List<Sphere> bulbVisuals = new ArrayList<>();
    private final AssetManager assetManager;

    private boolean nightMode = false;
    private boolean lowGraphicsMode = false;

    public LightingManager(AssetManager assetManager) {
        this.assetManager = assetManager;
        lightingGroup.getChildren().add(ambientLight);
        applyMode();
    }

    public Group getLightingGroup() {
        return lightingGroup;
    }

    public void addCeilingLight(double x, double y, double z, Sphere bulbVisual) {
        PointLight light = new PointLight();
        light.setTranslateX(x);
        light.setTranslateY(y);
        light.setTranslateZ(z);
        ceilingLights.add(light);
        lightingGroup.getChildren().add(light);
        if (bulbVisual != null) {
            bulbVisuals.add(bulbVisual);
        }
        applyMode();
    }

    public void addWindowSunlight(double x, double y, double z) {
        PointLight light = new PointLight();
        light.setTranslateX(x);
        light.setTranslateY(y);
        light.setTranslateZ(z);
        windowLights.add(light);
        lightingGroup.getChildren().add(light);
        applyMode();
    }

    public boolean isNightMode() {
        return nightMode;
    }

    public void setNightMode(boolean nightMode) {
        this.nightMode = nightMode;
        applyMode();
    }

    public void toggleNightMode() {
        setNightMode(!this.nightMode);
    }

    public boolean isLowGraphicsMode() {
        return lowGraphicsMode;
    }

    public void setLowGraphicsMode(boolean lowGraphicsMode) {
        this.lowGraphicsMode = lowGraphicsMode;
        applyMode();
    }

    public int getActivePointLightCount() {
        int count = 0;
        for (PointLight light : ceilingLights) {
            if (light.isLightOn()) {
                count++;
            }
        }
        for (PointLight light : windowLights) {
            if (light.isLightOn()) {
                count++;
            }
        }
        return count;
    }

    private void applyMode() {
        if (nightMode) {
            ambientLight.setColor(Color.rgb(58, 64, 86));
        } else {
            ambientLight.setColor(Color.rgb(122, 120, 115));
        }

        for (int i = 0; i < ceilingLights.size(); i++) {
            PointLight light = ceilingLights.get(i);
            boolean enabled = !lowGraphicsMode || (i % 2 == 0);
            light.setLightOn(enabled);
            light.setColor(nightMode ? Color.rgb(255, 214, 152) : Color.rgb(255, 240, 214));
        }

        for (Sphere bulb : bulbVisuals) {
            bulb.setMaterial(assetManager.getLampGlowMaterial(true));
        }

        for (PointLight windowLight : windowLights) {
            boolean enabled = !lowGraphicsMode && !nightMode;
            windowLight.setLightOn(enabled);
            windowLight.setColor(Color.rgb(212, 232, 255));
        }
    }
}
