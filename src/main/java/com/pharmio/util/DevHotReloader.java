package com.pharmio.util;

import javafx.application.Platform;
import javafx.scene.Scene;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Development-only CSS and FXML hot reloader using Java NIO WatchService.
 * Enabled only when -Dpharmio.dev=true or PHARMIO_DEV=true.
 */
public final class DevHotReloader {

    private static final Logger LOGGER = Logger.getLogger(DevHotReloader.class.getName());
    private static final boolean DEV_MODE = Boolean.parseBoolean(System.getProperty("pharmio.dev", "false"))
            || "true".equalsIgnoreCase(System.getenv("PHARMIO_DEV"));

    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static WatchService watchService;
    private static Thread watcherThread;

    private static Scene activeScene;
    private static String activeSubFxmlName;
    private static Runnable subViewReloader;
    private static Runnable sceneReloader;
    private static long lastReloadMs = 0;

    private DevHotReloader() {
    }

    public static boolean isDevMode() {
        return DEV_MODE;
    }

    public static void startIfDev() {
        if (!DEV_MODE || !STARTED.compareAndSet(false, true)) {
            return;
        }

        Path cssDir = Paths.get("src/main/resources/css").toAbsolutePath();
        Path fxmlDir = Paths.get("src/main/resources/fxml").toAbsolutePath();
        if (!Files.isDirectory(cssDir) && !Files.isDirectory(fxmlDir)) {
            LOGGER.warning("DevHotReloader: src/main/resources/css or fxml not found; skipping watcher.");
            return;
        }

        try {
            watchService = FileSystems.getDefault().newWatchService();
            if (Files.isDirectory(cssDir)) {
                cssDir.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
            }
            if (Files.isDirectory(fxmlDir)) {
                fxmlDir.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
            }

            watcherThread = new Thread(() -> watchLoop(cssDir), "pharmio-hot-reload");
            watcherThread.setDaemon(true);
            watcherThread.start();
            LOGGER.info("DevHotReloader started (CSS & FXML watching enabled, F5 to manual reload).");
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to start DevHotReloader", e);
        }
    }

    private static void watchLoop(Path cssDir) {
        while (!Thread.currentThread().isInterrupted()) {
            WatchKey key;
            try {
                key = watchService.take();
            } catch (Exception e) {
                break;
            }

            long now = System.currentTimeMillis();
            boolean shouldProcess = (now - lastReloadMs) > 250;

            for (WatchEvent<?> event : key.pollEvents()) {
                if (event.kind() == StandardWatchEventKinds.OVERFLOW || !shouldProcess) {
                    continue;
                }
                String fileName = event.context().toString();
                if (fileName.endsWith(".css")) {
                    lastReloadMs = now;
                    Platform.runLater(() -> reloadCss(cssDir.resolve(fileName)));
                } else if (fileName.endsWith(".fxml")) {
                    lastReloadMs = now;
                    Platform.runLater(() -> reloadFxml(fileName));
                }
            }

            if (!key.reset()) {
                break;
            }
        }
    }

    public static void registerScene(Scene scene, Runnable reloadAction) {
        activeScene = scene;
        sceneReloader = reloadAction;
    }

    public static void registerSubView(String fxmlPath, Runnable reloadAction) {
        activeSubFxmlName = fxmlPath != null ? Paths.get(fxmlPath).getFileName().toString() : null;
        subViewReloader = reloadAction;
    }

    public static void reloadAll() {
        if (!DEV_MODE) return;
        Path cssFile = Paths.get("src/main/resources/css/theme.css").toAbsolutePath();
        if (Files.exists(cssFile)) {
            reloadCss(cssFile);
        }
        if (subViewReloader != null) {
            try {
                subViewReloader.run();
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Manual FXML sub-view reload failed", e);
            }
        } else if (sceneReloader != null) {
            try {
                sceneReloader.run();
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Manual FXML scene reload failed", e);
            }
        }
    }

    private static void reloadCss(Path cssPath) {
        if (activeScene == null) return;
        try {
            String uri = cssPath.toUri().toString();
            activeScene.getStylesheets().clear();
            activeScene.getStylesheets().add(uri);
            LOGGER.info("Hot-reloaded CSS: " + cssPath.getFileName());
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "CSS hot-reload failed (keeping previous styles): " + e.getMessage(), e);
        }
    }

    private static void reloadFxml(String fileName) {
        try {
            if (activeSubFxmlName != null && activeSubFxmlName.equals(fileName) && subViewReloader != null) {
                subViewReloader.run();
                LOGGER.info("Hot-reloaded FXML sub-view: " + fileName);
            } else if (sceneReloader != null && ("login.fxml".equals(fileName) || "main_layout.fxml".equals(fileName))) {
                sceneReloader.run();
                LOGGER.info("Hot-reloaded FXML scene: " + fileName);
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "FXML hot-reload failed (keeping previous view): " + e.getMessage(), e);
        }
    }

    public static void stop() {
        if (watcherThread != null) {
            watcherThread.interrupt();
        }
        if (watchService != null) {
            try {
                watchService.close();
            } catch (IOException ignored) {
            }
        }
        STARTED.set(false);
    }
}
