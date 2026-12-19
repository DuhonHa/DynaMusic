package com.duhonha.dynamusic.controller;

import javafx.scene.Node;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DragEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

final class WindowFileDrop {

    private static final KeyCombination PASTE =
            new KeyCodeCombination(KeyCode.V, KeyCombination.SHORTCUT_DOWN);

    private WindowFileDrop() {
    }

    static void install(Node window, Consumer<List<File>> onDropped, Predicate<String> onText) {
        window.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (!PASTE.match(event) || event.getTarget() instanceof TextInputControl) return;
            List<File> pasted = Clipboard.getSystemClipboard().getFiles();
            if (OpenIntent.of(pasted).isEmpty()) {
                pasteText(onText, event);
                return;
            }
            onDropped.accept(pasted);
            event.consume();
        });
        window.setOnDragOver(event -> {
            if (!carriesOpenableFiles(event)) return;
            event.acceptTransferModes(TransferMode.COPY);
            event.consume();
        });
        window.setOnDragDropped(event -> {
            boolean accepted = carriesOpenableFiles(event);
            if (accepted) onDropped.accept(event.getDragboard().getFiles());
            event.setDropCompleted(accepted);
            event.consume();
        });
    }

    private static void pasteText(Predicate<String> onText, KeyEvent event) {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        if (clipboard.hasString() && onText.test(clipboard.getString())) event.consume();
    }

    private static boolean carriesOpenableFiles(DragEvent event) {
        if (event.getGestureSource() != null || !event.getDragboard().hasFiles()) return false;
        return !OpenIntent.of(event.getDragboard().getFiles()).isEmpty();
    }
}
