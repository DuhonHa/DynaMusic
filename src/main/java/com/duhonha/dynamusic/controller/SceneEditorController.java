package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundTarget;
import com.duhonha.dynamusic.model.Scene;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class SceneEditorController {

    private static final KeyCodeCombination PASTE = new KeyCodeCombination(KeyCode.V, KeyCombination.SHORTCUT_DOWN);

    @FXML private VBox editorRoot;
    @FXML private TextField txtSceneName;
    @FXML private Button btnDeleteScene;
    @FXML private VBox listHolder;
    @FXML private ScrollPane detailScroll;
    @FXML private VBox sceneBackgroundPane;
    @FXML private HBox footerHolder;
    @FXML private BackgroundEditorController backgroundEditorController;

    private SceneHost host;
    private Stage stage;
    private SlotListPane slotList;
    private EditorFooter footer;
    private EditorEntry current = EditorEntry.PAUSED;
    private boolean restoring = false;
    private final Map<EditorEntry, MoodTabContent> contents = new EnumMap<>(EditorEntry.class);
    private final Map<EditorEntry, SlotSnapshot> baselines = new EnumMap<>(EditorEntry.class);
    private final List<BackgroundEditorController> backgroundEditors = new ArrayList<>();
    private final SceneUndo undo = new SceneUndo();

    static SceneEditorController create(Window owner, SceneHost host) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    SceneEditorController.class.getResource("/views/scene_editor.fxml"));
            Parent root = loader.load();
            SceneEditorController controller = loader.getController();
            controller.init(root, owner, host);
            return controller;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load scene editor", e);
        }
    }

    private void init(Parent root, Window owner, SceneHost host) {
        this.host = host;
        SceneHost aware = new ChangeAwareHost(host, this::detectChanges);

        for (EditorEntry entry : EditorEntry.values()) {
            if (entry.slot() == null) continue;
            MoodTabContent content = new MoodTabContent(entry.slot(), host, aware, this::detectChanges);
            contents.put(entry, content);
            if (content.backgroundEditor() != null) backgroundEditors.add(content.backgroundEditor());
        }
        sceneBackgroundPane.getChildren().stream()
                .filter(Parent.class::isInstance)
                .forEach(n -> SlotBackgroundSection.stripTitle((Parent) n));
        backgroundEditorController.init(aware, BackgroundTarget.SCENE_DEFAULT);
        backgroundEditors.add(backgroundEditorController);

        slotList = new SlotListPane(this::summary, this::pick);
        listHolder.getChildren().add(slotList);
        footer = new EditorFooter(this::undoLast);
        footerHolder.getChildren().add(footer);
        showEntry(EditorEntry.PAUSED);

        txtSceneName.setOnAction(e -> commitName());
        txtSceneName.focusedProperty().addListener((o, had, has) -> {
            if (had && !has) commitName();
        });

        javafx.scene.Scene scene = new javafx.scene.Scene(root, 820, 660);
        scene.setFill(Color.web("#1e1e24"));
        var css = SceneEditorController.class.getResource("/styles/dark-theme.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);

        stage = new Stage();
        if (owner != null) {
            stage.initOwner(owner);
            if (owner instanceof Stage s) stage.getIcons().setAll(s.getIcons());
        }
        stage.setScene(scene);
        stage.setMinWidth(700);
        stage.setMinHeight(520);
        stage.setOnCloseRequest(e -> {
            if (!confirmDiscardAll()) e.consume();
        });
        stage.setOnHidden(e -> backgroundEditors.forEach(BackgroundEditorController::dispose));
    }

    void show() {
        if (stage.isShowing()) {
            stage.toFront();
            stage.requestFocus();
            return;
        }
        refresh();
        stage.show();
        listHolder.requestFocus();
    }

    void dispose() {
        backgroundEditors.forEach(BackgroundEditorController::dispose);
        if (stage != null) stage.hide();
    }

    void refreshAccent() {
        editorRoot.setId(host.windowMoodId());
    }

    void refresh() {
        refreshAccent();
        Scene scene = host.session().getActiveScene();
        stage.setTitle("Edit scene - " + scene.getName());
        txtSceneName.setText(scene.getName());
        btnDeleteScene.setDisable(host.session().getScenes().size() <= 1);
        contents.values().forEach(c -> c.showAll(scene));
        backgroundEditorController.refresh();
        captureBaselines(scene);
        undo.clear();
        footer.hideNow();
        slotList.refreshSummaries();
    }

    void refreshAuras() {
        Scene scene = host.session().getActiveScene();
        contents.values().forEach(c -> c.refresh(scene));
        detectChanges();
        slotList.refreshSummaries();
    }

    void refreshTracks() {
        Scene scene = host.session().getActiveScene();
        contents.values().forEach(c -> c.refreshTrack(scene));
        detectChanges();
        slotList.refreshSummaries();
    }

    void refreshBackground() {
        Scene scene = host.session().getActiveScene();
        contents.values().forEach(c -> c.refreshBackground(scene));
        backgroundEditorController.refreshLabel();
        detectChanges();
        slotList.refreshSummaries();
    }

    private String summary(EditorEntry entry) {
        return SlotSummary.of(host.session().getActiveScene(), entry);
    }

    private void captureBaselines(Scene scene) {
        for (EditorEntry entry : EditorEntry.values()) {
            baselines.put(entry, SlotSnapshot.of(scene, entry.slot()));
        }
    }

    private void detectChanges() {
        if (restoring || host == null || footer == null) return;
        Scene scene = host.session().getActiveScene();
        boolean changed = false;
        List<SlotSnapshot> previous = new ArrayList<>();
        for (EditorEntry entry : EditorEntry.values()) {
            SlotSnapshot now = SlotSnapshot.of(scene, entry.slot());
            SlotSnapshot before = baselines.get(entry);
            if (before != null && before.sameAs(now)) continue;
            if (before != null) previous.add(before);
            baselines.put(entry, now);
            changed = true;
        }
        undo.record(previous, System.currentTimeMillis());
        if (!changed) return;
        slotList.refreshSummaries();
        footer.flash();
    }

    private void undoLast() {
        undo.take().ifPresent(this::restore);
    }

    private void restore(List<SlotSnapshot> snapshots) {
        Scene scene = host.session().getActiveScene();
        restoring = true;
        try {
            for (SlotSnapshot snapshot : snapshots) restoreOne(scene, snapshot);
        } finally {
            restoring = false;
        }
        contents.values().forEach(c -> c.refresh(scene));
        contents.values().forEach(c -> c.refreshBackground(scene));
        backgroundEditorController.refreshLabel();
        slotList.refreshSummaries();
    }

    private void restoreOne(Scene scene, SlotSnapshot snapshot) {
        boolean track = snapshot.trackDiffers(scene);
        boolean aura = snapshot.auraDiffers(scene);
        snapshot.applyModelTo(scene);
        if (aura) host.onAuraEdited(snapshot.slot());
        host.saveSession();
        host.applyBackground();
        if (track) restoreTrack(snapshot);
        baselines.put(entryOf(snapshot.slot()), snapshot);
    }

    private void restoreTrack(SlotSnapshot snapshot) {
        TrackType type = TrackType.valueOf(snapshot.slot().name());
        if (snapshot.trackPath() == null) {
            host.clearTrack(type);
        } else {
            host.assignTrack(type, new File(snapshot.trackPath()));
        }
    }

    private static EditorEntry entryOf(AuraSlot slot) {
        for (EditorEntry entry : EditorEntry.values()) {
            if (entry.slot() == slot) return entry;
        }
        return EditorEntry.SCENE_BACKGROUND;
    }

    private BackgroundEditorController editorOf(EditorEntry entry) {
        if (entry == EditorEntry.SCENE_BACKGROUND) return backgroundEditorController;
        return contents.get(entry).backgroundEditor();
    }

    private void pick(EditorEntry entry) {
        if (entry == current) return;
        BackgroundEditorController leaving = editorOf(current);
        if (leaving != null) {
            if (leaving.hasUnappliedChanges() && !confirmDiscard(leaving)) return;
            leaving.discardChanges();
        }
        showEntry(entry);
    }

    private void showEntry(EditorEntry entry) {
        current = entry;
        slotList.select(entry);
        detailScroll.setContent(entry == EditorEntry.SCENE_BACKGROUND ? sceneBackgroundPane : contents.get(entry));
    }

    private void onKey(KeyEvent event) {
        if (!PASTE.match(event) || stage.getScene().getFocusOwner() instanceof TextInputControl) return;
        MoodTabContent content = contents.get(current);
        Clipboard clipboard = Clipboard.getSystemClipboard();
        if (content != null && clipboard.hasFiles() && content.pasteFiles(clipboard.getFiles())) event.consume();
    }

    private boolean confirmDiscardAll() {
        for (BackgroundEditorController editor : backgroundEditors) {
            if (editor.hasUnappliedChanges() && !confirmDiscard(editor)) return false;
        }
        return true;
    }

    private boolean confirmDiscard(BackgroundEditorController editor) {
        return ThemedDialog.confirm(
                stage,
                "Unapplied changes",
                "You have unapplied background changes for " + editor.targetLabel() + ". Discard them?",
                "Discard",
                "Cancel");
    }

    private void commitName() {
        Scene scene = host.session().getActiveScene();
        String name = txtSceneName.getText() == null ? "" : txtSceneName.getText().trim();
        if (name.isEmpty() || name.equals(scene.getName())) {
            txtSceneName.setText(scene.getName());
            return;
        }
        host.session().renameScene(scene.getId(), name);
        host.saveSession();
        host.onSceneRenamed();
        stage.setTitle("Edit scene - " + name);
    }

    @FXML
    private void onDuplicateScene() {
        if (!confirmDiscardAll()) return;
        Scene scene = host.session().getActiveScene();
        NamePrompt.ask(stage, "Duplicate scene", "Name:", scene.getName() + " copy")
                .ifPresent(host::duplicateActiveScene);
    }

    @FXML
    private void onExportScene() {
        host.exportScene();
    }

    @FXML
    private void onDeleteScene() {
        Scene scene = host.session().getActiveScene();
        if (host.session().getScenes().size() <= 1 || !confirmDiscardAll()) return;
        boolean confirmed = ThemedDialog.ask(stage, "Delete scene",
                "Delete scene \"" + scene.getName() + "\"?", "This cannot be undone.",
                "Delete scene", "Cancel");
        if (confirmed) host.deleteActiveScene();
    }
}
