package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.tags.TrackTagStore;
import javafx.geometry.Pos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;

import java.io.File;
import java.util.List;

final class LibraryCell extends TreeCell<File> {

    interface Host extends FileTrackMenuItems.Host {
        void createPlaylistFromFolder(File folder);

        void playFolder(File folder);
    }

    private final Host host;
    private final TrackTagStore tags;
    private final ContextMenu fileMenu = new ContextMenu();
    private final ContextMenu folderMenu = new ContextMenu();
    private final Tooltip nameTip = new Tooltip();

    LibraryCell(Host host, TrackTagStore tags) {
        this.host = host;
        this.tags = tags;
        setTextOverrun(OverrunStyle.ELLIPSIS);
        setAlignment(Pos.CENTER_LEFT);
        setPrefWidth(0);
        fileMenu.getItems().addAll(FileTrackMenuItems.create(host, this::getItem, () -> null));

        MenuItem newFromFolder = new MenuItem("New playlist from folder");
        newFromFolder.setOnAction(e -> host.createPlaylistFromFolder(getItem()));
        MenuItem playFolder = new MenuItem("Play folder");
        playFolder.setOnAction(e -> host.playFolder(getItem()));
        folderMenu.getItems().addAll(playFolder, new PlaylistTargetMenu(host, this::getItem), newFromFolder);

        setOnDragDetected(e -> {
            File f = getItem();
            if (f == null) return;
            Dragboard db = startDragAndDrop(TransferMode.COPY);
            ClipboardContent content = new ClipboardContent();
            content.putFiles(List.of(f));
            db.setContent(content);
            e.consume();
        });
    }

    private boolean isFolder() {
        TreeItem<File> node = getTreeItem();
        return node != null && !node.getChildren().isEmpty();
    }

    @Override
    protected void updateItem(File item, boolean empty) {
        super.updateItem(item, empty);
        UnplayableStyle.apply(this, empty ? null : item);
        if (empty || item == null) {
            setText(null);
            setContextMenu(null);
            return;
        }
        if (isFolder()) {
            setText("📁 " + item.getName());
            setContextMenu(folderMenu);
            return;
        }
        setText(FolderTrackText.label(item, tags.peek(item)));
        setContextMenu(fileMenu);
        if (getTooltip() == null) {
            nameTip.setText(item.getName());
            setTooltip(nameTip);
        }
    }
}
