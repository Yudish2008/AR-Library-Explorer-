package com.arlibrary.app;

import com.arlibrary.utils.Configuration;
import javafx.application.Application;

/**
 * Application entry point.
 * Launches {@link LibraryApplication} from a plain Java main class so the app
 * runs cleanly from Eclipse, Maven, and packaged Windows builds.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (!Configuration.isJavaVersionSupported()) {
            System.err.printf(
                    "Java %d or higher is required, but detected Java %d.%n",
                    Configuration.REQUIRED_JAVA_FEATURE_VERSION,
                    Configuration.getRuntimeJavaFeatureVersion()
            );
            System.exit(1);
        }

        Application.launch(LibraryApplication.class, args);
    }
}
