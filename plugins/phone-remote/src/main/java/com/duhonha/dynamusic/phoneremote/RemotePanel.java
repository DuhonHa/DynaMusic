package com.duhonha.dynamusic.phoneremote;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;

final class RemotePanel {

    private static final int SMALL_SCALE = 4;
    private static final int BIG_SCALE = 10;

    private final TextField link = new TextField();
    private final Label status = new Label();
    private final QrCanvas qr = new QrCanvas(SMALL_SCALE);
    private Stage bigWindow;
    private QrCanvas bigQr;

    RemotePanel(Pane parent, Runnable newLink) {
        Label hint = new Label("Scan the code with your phone's camera, on the same Wi-Fi. "
                + "Then use Add to Home screen to keep DynaMusic Remote as an app.");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        hint.getStyleClass().add("plugins-description");
        link.setEditable(false);
        HBox.setHgrow(link, Priority.ALWAYS);
        Button copy = new Button("Copy link");
        copy.setOnAction(e -> copyLink());
        Button renew = new Button("New link");
        renew.setOnAction(e -> {
            newLink.run();
            status.setText("New link made. Phones with the old one have to scan again.");
        });
        HBox row = new HBox(6, link, copy, renew);
        status.setWrapText(true);
        status.setMinHeight(Region.USE_PREF_SIZE);
        status.getStyleClass().add("plugins-description");
        HBox code = new HBox(qr);
        code.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(6, hint, code, row, status);
        box.setPadding(new Insets(4, 0, 4, 0));
        parent.getChildren().add(box);
    }

    void showLink(String url) {
        link.setText(url);
        qr.show(url);
        if (bigQr != null) bigQr.show(url);
        status.setText("If Windows asks about the firewall, allow private networks.");
    }

    void showError(String message) {
        link.setText("");
        qr.show("");
        status.setText(message);
    }

    void copyLink() {
        if (link.getText().isEmpty()) return;
        ClipboardContent content = new ClipboardContent();
        content.putString(link.getText());
        Clipboard.getSystemClipboard().setContent(content);
        status.setText("Link copied. Send it to your phone.");
    }

    void showBig(Window owner) {
        if (link.getText().isEmpty()) return;
        if (bigWindow == null) {
            bigQr = new QrCanvas(BIG_SCALE);
            StackPane root = new StackPane(bigQr);
            root.setPadding(new Insets(16));
            Scene scene = new Scene(root, Color.WHITE);
            bigWindow = new Stage();
            if (owner != null) bigWindow.initOwner(owner);
            bigWindow.setTitle("DynaMusic Remote");
            bigWindow.setScene(scene);
        }
        bigQr.show(link.getText());
        bigWindow.sizeToScene();
        bigWindow.show();
        bigWindow.toFront();
    }

    void close() {
        if (bigWindow != null) bigWindow.close();
    }
}
