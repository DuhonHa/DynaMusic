package com.duhonha.dynamusic;

import com.duhonha.dynamusic.controller.PlayerController;
import com.duhonha.dynamusic.ambiance.BoomerangBaker;
import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.config.SessionConfigManager;
import com.duhonha.dynamusic.service.DataFolderMigration;
import com.duhonha.dynamusic.service.FfmpegLocator;
import com.duhonha.dynamusic.service.OpenRequest;
import com.duhonha.dynamusic.service.SingleInstance;
import com.duhonha.dynamusic.service.WindowsCommandLine;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MusicServiceStarter extends Application {

    private final SingleInstance singleInstance = SingleInstance.forCurrentUser();
    private List<File> launchFiles = List.of();

    @Override
    public void init() {
        OpenRequest launch = OpenRequest.fromPaths(
                WindowsCommandLine.unicodeArguments(getParameters().getRaw()));
        launchFiles = launch.files();
        boolean runningElsewhere = singleInstance.claim() == SingleInstance.Role.SECONDARY;
        if (runningElsewhere && singleInstance.forward(launch)) System.exit(0);
        if (!runningElsewhere) DataFolderMigration.migrateIfNeeded();
    }

    @Override
    public void stop() {
        singleInstance.close();
    }

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/player_view.fxml"));
        Parent root = loader.load();

        stage.setTitle("DynaMusic Player");

        Image appIcon = new Image(getClass().getResource("/icon.png").toExternalForm());
        stage.getIcons().add(appIcon);
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                for (Window w : change.getAddedSubList()) {
                    if (w instanceof Stage s && s.getIcons().isEmpty()) s.getIcons().add(appIcon);
                }
            }
        });

        MainWindow.useNativeFrame(stage);

        Scene scene = new Scene(root);
        scene.setFill(MainWindow.BACKGROUND);

        // Conectamos el archivo CSS
        try {
            scene.getStylesheets().add(getClass().getResource("/styles/dark-theme.css").toExternalForm());
        } catch (Exception e) {
            System.out.println("No se encontró el archivo CSS de estilos, se usará el diseño nativo.");
        }

        stage.setScene(scene);

        // Captura de teclado numérico - 1, 2, 3, 4
        PlayerController controller = loader.getController();
        controller.setHostServices(getHostServices());
        stage.setOnCloseRequest(e -> {
            e.consume();
            controller.shutdownApp();
        });

        // Sondeo de ffmpeg: se inyecta ANTES de applySession para que la restauración
        // del boomerang sepa si ffmpeg está disponible antes de intentar un re-bake
        controller.setFfmpegAvailable(BoomerangBaker.isFfmpegAvailable());
        FfmpegLocator.onResolved(() -> Platform.runLater(
                () -> controller.setFfmpegAvailable(BoomerangBaker.isFfmpegAvailable())));

        // Auto-carga de sesión guardada (G3): se aplica ANTES de stage.show()
        // para que la UI refleje el estado anterior desde el primer render
        SessionConfigManager sessionManager = new SessionConfigManager();
        SessionConfig savedSession = sessionManager.load();
        controller.applySession(savedSession);

        Set<KeyCode> heldKeys = new HashSet<>();
        stage.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) heldKeys.clear();
        });

        scene.setOnKeyPressed(e -> {
            if (heldKeys.contains(e.getCode())) return;
            heldKeys.add(e.getCode());
            if (!controller.moodKeysEnabled()) return;
            if (scene.getFocusOwner() instanceof TextInputControl) return;
            switch (e.getCode()) {
                case DIGIT1, NUMPAD1 -> controller.switchTrack(TrackType.PAUSED);
                case DIGIT2, NUMPAD2 -> controller.switchTrack(TrackType.NORMAL);
                case DIGIT3, NUMPAD3 -> controller.switchTrack(TrackType.RAGED);
                case DIGIT4, NUMPAD4 -> controller.switchTrack(TrackType.ADVANTAGE);
            }
        });

        scene.setOnKeyReleased(e -> heldKeys.remove(e.getCode()));

        interceptSpaceBeforeFocusedButton(scene, heldKeys, controller);

        MainWindow.sizeForScreen(stage);

        stage.show();
        controller.installTray(stage);

        Platform.runLater(() -> controller.openFiles(launchFiles));
        Platform.runLater(controller::showWhatsNew);
        singleInstance.listen(request -> Platform.runLater(() -> {
            bringToFront(stage);
            controller.openFiles(request.files());
        }));
    }

    private static void bringToFront(Stage stage) {
        stage.show();
        stage.setIconified(false);
        stage.toFront();
        stage.requestFocus();
    }

    private static void interceptSpaceBeforeFocusedButton(
            Scene scene, Set<KeyCode> heldKeys, PlayerController controller) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (!isPlaybackShortcut(e, scene)) return;
            e.consume();
            if (heldKeys.add(KeyCode.SPACE)) controller.toggleLastUsedPlayer();
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            if (!isPlaybackShortcut(e, scene)) return;
            e.consume();
            heldKeys.remove(KeyCode.SPACE);
        });
    }

    private static boolean isPlaybackShortcut(KeyEvent e, Scene scene) {
        return e.getCode() == KeyCode.SPACE && !(scene.getFocusOwner() instanceof TextInputControl);
    }

    public static void main(String[] args) {
        MainWindow.enablePreviewFeatures();
        launch(args);
    }
}
