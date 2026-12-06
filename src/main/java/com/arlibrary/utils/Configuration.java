package com.arlibrary.utils;

/**
 * Central application configuration and runtime environment constants
 * for the AR Library Explorer &amp; Reading Companion.
 */
public final class Configuration {

    public static final String APP_TITLE = "AR Library Explorer & Reading Companion";
    public static final String APP_VERSION = "1.0.0-STAGE1";

    public static final int DEFAULT_WINDOW_WIDTH = 1280;
    public static final int DEFAULT_WINDOW_HEIGHT = 800;
    public static final int MIN_WINDOW_WIDTH = 960;
    public static final int MIN_WINDOW_HEIGHT = 600;

    public static final double CAMERA_NEAR_CLIP = 0.1;
    public static final double CAMERA_FAR_CLIP = 10000.0;
    public static final double CAMERA_FIELD_OF_VIEW = 45.0;

    public static final int REQUIRED_JAVA_FEATURE_VERSION = 21;

    private boolean lowGraphicsMode;
    private boolean antialiasingEnabled;

    public Configuration() {
        this.lowGraphicsMode = false;
        this.antialiasingEnabled = true;
    }

    public boolean isLowGraphicsMode() {
        return lowGraphicsMode;
    }

    public void setLowGraphicsMode(boolean lowGraphicsMode) {
        this.lowGraphicsMode = lowGraphicsMode;
    }

    public boolean isAntialiasingEnabled() {
        return antialiasingEnabled && !lowGraphicsMode;
    }

    public void setAntialiasingEnabled(boolean antialiasingEnabled) {
        this.antialiasingEnabled = antialiasingEnabled;
    }

    public static int getRuntimeJavaFeatureVersion() {
        return Runtime.version().feature();
    }

    public static boolean isJavaVersionSupported() {
        return getRuntimeJavaFeatureVersion() >= REQUIRED_JAVA_FEATURE_VERSION;
    }

    public static String getJavaFXVersion() {
        String fxVersion = System.getProperty("javafx.runtime.version");
        return (fxVersion != null && !fxVersion.isBlank()) ? fxVersion : "Unknown";
    }
}
