package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.component.FilledSlider;
import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraPreset;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

final class AuraLookSection extends VBox {

    private final AuraSlot slot;
    private final SceneHost host;
    private final Runnable onChanged;
    private boolean updating = false;

    private final ToggleGroup presetGroup = new ToggleGroup();
    private final Map<AuraPreset, ToggleButton> presetButtons = new EnumMap<>(AuraPreset.class);
    private final ColorPicker cpPrimary = new ColorPicker();
    private final ColorPicker cpSecondary = new ColorPicker();
    private final CheckBox cbVignette = new CheckBox("Vignette");
    private final CheckBox cbEdgeGlow = new CheckBox("Edge glow");
    private final CheckBox cbEmbers = new CheckBox("Embers");
    private final CheckBox cbPulse = new CheckBox("Background pulse");
    private final FilledSlider sldIntensity = new FilledSlider(0, 1, 0.5);
    private final FilledSlider sldReactivity = new FilledSlider(0, 1, 0.5);
    private final Label lblIntensity = new Label();
    private final Label lblReactivity = new Label();

    AuraLookSection(AuraSlot slot, SceneHost host, Runnable onChanged) {
        this.slot = slot;
        this.host = host;
        this.onChanged = onChanged;
        setSpacing(8);

        Label header = new Label("LOOK");
        header.getStyleClass().add("lbl-session-title");
        TitledPane customize = new TitledPane("Customize", buildCustomize());
        customize.setExpanded(false);
        customize.getStyleClass().add("customize-pane");
        getChildren().addAll(header, buildChips(), customize);
    }

    void refresh(Scene scene) {
        updating = true;
        try {
            AuraConfig aura = scene.getAura(slot);
            ToggleButton tb = presetButtons.get(aura.getPreset());
            if (tb != null) tb.setSelected(true);
            cpPrimary.setValue(Color.web(aura.getPrimaryColor()));
            cpSecondary.setValue(Color.web(aura.getSecondaryColor()));
            cbVignette.setSelected(aura.isVignette());
            cbEdgeGlow.setSelected(aura.isEdgeGlow());
            cbEmbers.setSelected(aura.isEmbers());
            cbPulse.setSelected(aura.isBackgroundPulse());
            sldIntensity.setValue(aura.getIntensity());
            sldReactivity.setValue(aura.getReactivity());
            lblIntensity.setText(percent(aura.getIntensity()));
            lblReactivity.setText(percent(aura.getReactivity()));
        } finally {
            updating = false;
        }
    }

    private Node buildChips() {
        FlowPane row = new FlowPane(6, 6);
        for (AuraPreset p : AuraPreset.values()) {
            ToggleButton tb = new ToggleButton(SlotSummary.capitalize(p.name()));
            tb.getStyleClass().addAll("btn-secondary", "btn-preset", "preset-chip");
            tb.setGraphic(new Circle(5, Color.web(p.defaultPrimary())));
            tb.setToggleGroup(presetGroup);
            tb.setOnAction(e -> {
                tb.setSelected(true);
                if (!updating) pickPreset(p);
            });
            presetButtons.put(p, tb);
            row.getChildren().add(tb);
        }
        return row;
    }

    private VBox buildCustomize() {
        VBox box = new VBox(12, buildColors(), buildLayers(), buildLevels());
        box.getStyleClass().add("customize-content");
        return box;
    }

    private Node buildColors() {
        cpPrimary.setOnAction(e -> {
            if (!updating) edit(a -> a.setPrimaryColor(toHex(cpPrimary.getValue())));
        });
        cpSecondary.setOnAction(e -> {
            if (!updating) edit(a -> a.setSecondaryColor(toHex(cpSecondary.getValue())));
        });
        HBox row = new HBox(10, labeled("Primary", cpPrimary), labeled("Secondary", cpSecondary));
        row.setAlignment(Pos.CENTER_LEFT);
        return section("COLORS", row);
    }

    private Node buildLayers() {
        cbVignette.setOnAction(e -> { if (!updating) edit(a -> a.setVignette(cbVignette.isSelected())); });
        cbEdgeGlow.setOnAction(e -> { if (!updating) edit(a -> a.setEdgeGlow(cbEdgeGlow.isSelected())); });
        cbEmbers.setOnAction(e -> { if (!updating) edit(a -> a.setEmbers(cbEmbers.isSelected())); });
        cbPulse.setOnAction(e -> { if (!updating) edit(a -> a.setBackgroundPulse(cbPulse.isSelected())); });
        FlowPane row = new FlowPane(16, 6, cbVignette, cbEdgeGlow, cbEmbers, cbPulse);
        return section("LAYERS", row);
    }

    private Node buildLevels() {
        sldIntensity.valueProperty().addListener((o, ov, nv) -> {
            lblIntensity.setText(percent(nv.doubleValue()));
            if (!updating) edit(a -> a.setIntensity(nv.doubleValue()));
        });
        sldReactivity.valueProperty().addListener((o, ov, nv) -> {
            lblReactivity.setText(percent(nv.doubleValue()));
            if (!updating) edit(a -> a.setReactivity(nv.doubleValue()));
        });
        return section("LEVELS",
                levelRow("Intensity", sldIntensity, lblIntensity),
                levelRow("Reactivity", sldReactivity, lblReactivity));
    }

    private void pickPreset(AuraPreset preset) {
        Scene scene = host.session().getActiveScene();
        AuraConfig fresh = preset.defaults();
        fresh.setReactivity(scene.getAura(slot).getReactivity());
        scene.setAura(slot, fresh);
        refresh(scene);
        host.onAuraEdited(slot);
        onChanged.run();
    }

    private void edit(Consumer<AuraConfig> change) {
        change.accept(host.session().getActiveScene().getAura(slot));
        host.onAuraEdited(slot);
        onChanged.run();
    }

    private static VBox section(String title, Node... content) {
        Label header = new Label(title);
        header.getStyleClass().add("lbl-session-title");
        VBox box = new VBox(6, header);
        box.getChildren().addAll(content);
        return box;
    }

    private static VBox labeled(String text, Node control) {
        Label l = new Label(text);
        l.getStyleClass().add("lbl-preview-track");
        return new VBox(4, l, control);
    }

    private static HBox levelRow(String text, FilledSlider slider, Label value) {
        Label name = new Label(text);
        name.setMinWidth(80);
        value.getStyleClass().add("lbl-time");
        HBox.setHgrow(slider, Priority.ALWAYS);
        HBox row = new HBox(10, name, slider, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static String percent(double v) {
        return Math.round(v * 100) + "%";
    }

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
