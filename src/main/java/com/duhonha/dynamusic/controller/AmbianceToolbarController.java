package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.enums.TrackType;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;

import java.util.List;

public final class AmbianceToolbarController {

    interface Host {
        AmbianceCoordinator ambiance();

        SessionConfig session();

        void saveSession();

        void switchTrack(TrackType type, boolean startPlaying);

        void togglePlayback();

        default boolean canSwitchTrack(TrackType type) {
            return false;
        }
    }


    private static final int AUTO_SCREEN_MENU_INDEX = 0;

    @FXML private HBox ambianceBlock;
    @FXML private StackPane thumbBox;
    @FXML private ImageView thumbView;
    @FXML private Label lblWhere;
    @FXML private ToggleButton btnOnScreen;
    @FXML private MenuButton btnScreenMenu;

    private final ToggleGroup screenGroup = new ToggleGroup();
    private final CheckMenuItem fullscreenItem = new CheckMenuItem("Fullscreen");
    private AmbianceThumbnail thumbnail;
    private Host host;

    void attach(Host host) {
        this.host = host;
        thumbnail = new AmbianceThumbnail(thumbView, host.ambiance()::snapshot,
                this::thumbnailWanted, this::refreshStatus);
        fullscreenItem.setOnAction(e -> host.ambiance().setFullscreen(fullscreenItem.isSelected()));
        host.ambiance().setOnVisibilityChanged(this::showVisibility);
        host.ambiance().setOnFullscreenChanged(this::showFullscreen);
        host.ambiance().setMoodRequester(host::switchTrack);
        host.ambiance().setMoodGate(host::canSwitchTrack);
        host.ambiance().setOnTogglePlayback(host::togglePlayback);
        host.ambiance().startPlugins();
        populateScreenMenu();
        Screen.getScreens().addListener((ListChangeListener<Screen>) change ->
            restoreScreen(host.session().getAmbianceScreenIndex()));
        showVisibility(host.ambiance().isVisible());
    }

    void restoreScreen(int savedScreenIndex) {
        populateScreenMenu();
        int menuTarget = savedScreenIndex < 0 ? AUTO_SCREEN_MENU_INDEX : savedScreenIndex + 1;
        selectScreenItem(menuTarget < screenItemCount() ? menuTarget : AUTO_SCREEN_MENU_INDEX);
        host.ambiance().applyScreen(savedScreenIndex);
        refreshStatus();
    }

    @FXML
    private void onToggleAmbiance() {
        if (host.ambiance().isVisible()) host.ambiance().hide();
        else showAmbiance();
    }

    private void showAmbiance() {
        host.ambiance().show();
        if (host.session().isAmbianceIntroduced()) return;
        host.session().markAmbianceIntroduced();
        host.saveSession();
    }

    private void showVisibility(boolean showing) {
        btnOnScreen.setSelected(showing);
        if (showing) thumbnail.start();
        else thumbnail.stop();
        refreshStatus();
    }

    private void showFullscreen(boolean on) {
        fullscreenItem.setSelected(on);
        refreshStatus();
    }

    private boolean thumbnailWanted() {
        return ambianceBlock.isVisible() && thumbBox.isVisible() && host.ambiance().isVisible();
    }

    private void refreshStatus() {
        AmbianceCoordinator ambiance = host.ambiance();
        lblWhere.setText(AmbianceStatus.subtitle(
                ambiance.isVisible(), ambiance.screenNumber(), ambiance.isFullscreen()));
    }

    private void populateScreenMenu() {
        int previousIndex = selectedScreenItem();
        List<Screen> screens = Screen.getScreens();

        btnScreenMenu.getItems().clear();
        screenGroup.getToggles().clear();
        addScreenItem("Auto (recommended)", AUTO_SCREEN_MENU_INDEX);
        for (int i = 0; i < screens.size(); i++) {
            Screen s = screens.get(i);
            int w = (int) s.getBounds().getWidth();
            int h = (int) s.getBounds().getHeight();
            String tag = s.equals(Screen.getPrimary()) ? " (primary)" : "";
            addScreenItem("Screen " + (i + 1) + " — " + w + "x" + h + tag, i + 1);
        }
        btnScreenMenu.getItems().addAll(new SeparatorMenuItem(), fullscreenItem);
        fullscreenItem.setSelected(host.ambiance().isFullscreen());

        selectScreenItem(previousIndex >= 0 && previousIndex < screenItemCount()
                ? previousIndex : AUTO_SCREEN_MENU_INDEX);
    }

    private void addScreenItem(String text, int menuIndex) {
        RadioMenuItem item = new RadioMenuItem(text);
        item.setToggleGroup(screenGroup);
        item.setOnAction(e -> onScreenSelected(menuIndex));
        btnScreenMenu.getItems().add(item);
    }

    private int screenItemCount() {
        return screenGroup.getToggles().size();
    }

    private int selectedScreenItem() {
        Toggle selected = screenGroup.getSelectedToggle();
        return selected == null ? -1 : btnScreenMenu.getItems().indexOf(selected);
    }

    private void selectScreenItem(int index) {
        if (index < 0 || index >= screenItemCount()) return;
        ((RadioMenuItem) btnScreenMenu.getItems().get(index)).setSelected(true);
    }

    private void onScreenSelected(int menuIndex) {
        int resolvedIndex = menuIndex <= AUTO_SCREEN_MENU_INDEX ? -1 : menuIndex - 1;
        host.session().setAmbianceScreenIndex(resolvedIndex);
        host.saveSession();
        host.ambiance().applyScreen(resolvedIndex);
        refreshStatus();
    }
}
