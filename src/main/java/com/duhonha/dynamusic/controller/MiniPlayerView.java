package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.component.FilledSlider;
import com.duhonha.dynamusic.component.IconButton;
import com.duhonha.dynamusic.component.Icons;
import com.duhonha.dynamusic.component.PlayPauseButton;
import com.duhonha.dynamusic.component.SeekBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.HeaderBar;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

final class MiniPlayerView {

    private static final double SQUARE_PADDING = 16;
    private static final double PILL_PADDING = 10;
    private static final double PILL_COVER = 64;
    private static final double CORNER_DIAMETER = 14;
    private static final double PILL_VOLUME_WIDTH = 80;
    private static final double PILL_VOLUME_HIDES_BELOW = 470;

    final ImageView cover = new ImageView();
    final Label title = new Label();
    final Label artist = new Label();
    final IconButton previous = new IconButton();
    final PlayPauseButton playPause = new PlayPauseButton();
    final IconButton next = new IconButton();
    final SeekBar seekBar = new SeekBar();
    final FilledSlider volume = new FilledSlider(0, 1, 1);
    final IconButton reshape = new IconButton();
    final IconButton back = new IconButton();
    final StackPane root;

    private final Rectangle coverClip = new Rectangle();
    private final StackPane coverBox = new StackPane();
    private final StackPane body = new StackPane();
    private MiniPlayerShape shape;

    MiniPlayerView() {
        HeaderBar dragArea = new HeaderBar();
        dragArea.getStyleClass().add("mini-player-drag");
        root = new StackPane(dragArea, body);
        root.getStyleClass().addAll("main-container", "mini-player");
        body.setPickOnBounds(false);
        coverBox.setPickOnBounds(false);
        coverBox.setMinSize(0, 0);
        coverBox.setPrefSize(0, 0);
        coverBox.layoutBoundsProperty().addListener((obs, oldBounds, newBounds) -> fitCover());
        cover.setPreserveRatio(true);
        cover.setSmooth(true);
        cover.setMouseTransparent(true);
        coverClip.setArcWidth(CORNER_DIAMETER);
        coverClip.setArcHeight(CORNER_DIAMETER);
        cover.setClip(coverClip);
        cover.layoutBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
            coverClip.setWidth(newBounds.getWidth());
            coverClip.setHeight(newBounds.getHeight());
        });
        title.getStyleClass().addAll("now-playing-title", "mini-player-title");
        artist.getStyleClass().addAll("now-playing-detail", "mini-player-artist");
        title.setMouseTransparent(true);
        artist.setMouseTransparent(true);
        title.setMinWidth(0);
        artist.setMinWidth(0);
        previous.setIcon(Icons.PREVIOUS);
        previous.setHint("Previous track");
        next.setIcon(Icons.NEXT);
        next.setHint("Next track");
        back.setIcon(Icons.EXPAND);
        back.setHint("Back to the main window");
        volume.setBlockIncrement(0.05);
        seekBar.setMinWidth(0);
        root.widthProperty().addListener((obs, oldWidth, newWidth) -> fitPillVolume());
        root.heightProperty().addListener((obs, oldHeight, newHeight) -> fitCover());
    }

    MiniPlayerShape shape() {
        return shape;
    }

    void arrange(MiniPlayerShape next) {
        if (next == shape) return;
        shape = next;
        reshape.setIcon(next == MiniPlayerShape.SQUARE ? Icons.UNFOLD_LESS : Icons.UNFOLD_MORE);
        reshape.setHint(next == MiniPlayerShape.SQUARE ? "Compact mini player" : "Show the cover");
        body.getChildren().setAll(next == MiniPlayerShape.SQUARE ? square() : pill());
        fitPillVolume();
        fitCover();
    }

    private Node square() {
        coverBox.getChildren().setAll(cover);
        title.setAlignment(Pos.CENTER);
        artist.setAlignment(Pos.CENTER);
        title.setMaxWidth(Double.MAX_VALUE);
        artist.setMaxWidth(Double.MAX_VALUE);
        volume.setPrefWidth(Region.USE_COMPUTED_SIZE);
        volume.setMinWidth(0);
        HBox transport = row(Pos.CENTER, 18, previous, playPause, next);
        HBox bottom = row(Pos.CENTER_LEFT, 6, volume, reshape, back);
        HBox.setHgrow(volume, Priority.ALWAYS);
        VBox layout = column(10, coverBox, title, artist, seekBar, transport, bottom);
        VBox.setVgrow(coverBox, Priority.ALWAYS);
        layout.setPadding(new Insets(SQUARE_PADDING));
        return layout;
    }

    private Node pill() {
        coverBox.getChildren().clear();
        title.setAlignment(Pos.CENTER_LEFT);
        artist.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(volume, Priority.NEVER);
        volume.setPrefWidth(PILL_VOLUME_WIDTH);
        volume.setMinWidth(PILL_VOLUME_WIDTH);
        VBox info = column(0, title, artist, seekBar);
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);
        HBox layout = row(Pos.CENTER_LEFT, 8, cover, info, previous, playPause, next, volume, reshape, back);
        layout.setPadding(new Insets(PILL_PADDING, PILL_PADDING + 4, PILL_PADDING, PILL_PADDING));
        return layout;
    }

    private void fitCover() {
        if (shape == MiniPlayerShape.PILL) {
            double side = Math.min(PILL_COVER, Math.max(0, root.getHeight() - 2 * PILL_PADDING));
            setCoverSide(side);
            return;
        }
        setCoverSide(Math.max(0, Math.min(coverBox.getWidth(), coverBox.getHeight())));
    }

    private void setCoverSide(double side) {
        cover.setFitWidth(side);
        cover.setFitHeight(side);
    }

    private void fitPillVolume() {
        boolean show = shape != MiniPlayerShape.PILL || root.getWidth() >= PILL_VOLUME_HIDES_BELOW;
        volume.setVisible(show);
        volume.setManaged(show);
    }

    private static HBox row(Pos alignment, double spacing, Node... children) {
        HBox row = new HBox(spacing, children);
        row.setAlignment(alignment);
        row.setPickOnBounds(false);
        return row;
    }

    private static VBox column(double spacing, Node... children) {
        VBox column = new VBox(spacing, children);
        column.setFillWidth(true);
        column.setPickOnBounds(false);
        return column;
    }
}
