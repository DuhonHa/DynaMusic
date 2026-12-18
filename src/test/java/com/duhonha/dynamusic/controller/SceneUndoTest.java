package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraPreset;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundConfig;
import com.duhonha.dynamusic.model.Scene;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneUndoTest {

    private static Scene scene() {
        Scene scene = new Scene("S");
        scene.ensureAuras();
        return scene;
    }

    @Test
    void snapshotDetectsPresetChange() {
        Scene scene = scene();
        SlotSnapshot before = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        scene.setAura(AuraSlot.NORMAL, AuraPreset.FIRE.defaults());
        assertFalse(before.sameAs(SlotSnapshot.of(scene, AuraSlot.NORMAL)));
    }

    @Test
    void snapshotDetectsTrackChange() {
        Scene scene = scene();
        SlotSnapshot before = SlotSnapshot.of(scene, AuraSlot.RAGED);
        scene.setAssignment(TrackType.RAGED, "song.flac");
        SlotSnapshot after = SlotSnapshot.of(scene, AuraSlot.RAGED);
        assertFalse(before.sameAs(after));
        assertTrue(before.trackDiffers(scene));
        assertNull(before.trackPath());
    }

    @Test
    void restoresPresetAndOwnBackground() {
        Scene scene = scene();
        BackgroundConfig own = new BackgroundConfig();
        own.setPath("bg.png");
        scene.setBackground(AuraSlot.PAUSED, own);
        SlotSnapshot before = SlotSnapshot.of(scene, AuraSlot.PAUSED);

        scene.clearBackground(AuraSlot.PAUSED);
        scene.setAura(AuraSlot.PAUSED, AuraPreset.HOLY.defaults());
        assertFalse(before.sameAs(SlotSnapshot.of(scene, AuraSlot.PAUSED)));

        before.applyModelTo(scene);
        assertTrue(scene.hasOwnBackground(AuraSlot.PAUSED));
        assertEquals("bg.png", scene.backgroundFor(AuraSlot.PAUSED).getPath());
        assertEquals(AuraPreset.SHADOW, scene.getAura(AuraSlot.PAUSED).getPreset());
    }

    @Test
    void restoresMissingOwnBackgroundAsSceneBackground() {
        Scene scene = scene();
        SlotSnapshot before = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        BackgroundConfig own = new BackgroundConfig();
        own.setPath("x.png");
        scene.setBackground(AuraSlot.NORMAL, own);
        before.applyModelTo(scene);
        assertFalse(scene.hasOwnBackground(AuraSlot.NORMAL));
    }

    @Test
    void takeReturnsLastChangeOnce() {
        SceneUndo undo = new SceneUndo();
        SlotSnapshot snap = SlotSnapshot.of(scene(), AuraSlot.NORMAL);
        assertFalse(undo.available());
        undo.record(List.of(snap), 0);
        assertTrue(undo.available());
        assertEquals(List.of(snap), undo.take().orElseThrow());
        assertFalse(undo.available());
    }

    @Test
    void burstOnSameSlotKeepsEarliestState() {
        SceneUndo undo = new SceneUndo();
        Scene scene = scene();
        SlotSnapshot first = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        scene.getAura(AuraSlot.NORMAL).setIntensity(0.9);
        SlotSnapshot second = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        undo.record(List.of(first), 0);
        undo.record(List.of(second), 100);
        assertEquals(List.of(first), undo.take().orElseThrow());
    }

    @Test
    void laterChangeOrOtherSlotReplacesState() {
        SceneUndo undo = new SceneUndo();
        Scene scene = scene();
        SlotSnapshot normal = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        SlotSnapshot raged = SlotSnapshot.of(scene, AuraSlot.RAGED);
        undo.record(List.of(normal), 0);
        undo.record(List.of(raged), 100);
        assertEquals(List.of(raged), undo.take().orElseThrow());
        undo.record(List.of(normal), 0);
        undo.record(List.of(raged), SceneUndo.COALESCE_MS + 1);
        assertEquals(List.of(raged), undo.take().orElseThrow());
    }

    @Test
    void oneStepHoldsEveryChangedEntry() {
        SceneUndo undo = new SceneUndo();
        Scene scene = scene();
        SlotSnapshot normal = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        SlotSnapshot raged = SlotSnapshot.of(scene, AuraSlot.RAGED);
        undo.record(List.of(normal, raged), 0);
        assertEquals(List.of(normal, raged), undo.take().orElseThrow());
        assertFalse(undo.available());
    }

    @Test
    void burstOnSameSetKeepsEarliestStates() {
        SceneUndo undo = new SceneUndo();
        Scene scene = scene();
        SlotSnapshot normal = SlotSnapshot.of(scene, AuraSlot.NORMAL);
        SlotSnapshot raged = SlotSnapshot.of(scene, AuraSlot.RAGED);
        scene.getAura(AuraSlot.NORMAL).setIntensity(0.9);
        undo.record(List.of(normal, raged), 0);
        undo.record(List.of(SlotSnapshot.of(scene, AuraSlot.NORMAL), raged), 100);
        assertSame(normal, undo.take().orElseThrow().get(0));
    }

    @Test
    void summaryShowsPresetAndTrack() {
        Scene scene = scene();
        assertEquals("Holy \u00b7 No track", SlotSummary.of(scene, EditorEntry.NORMAL));
        scene.setAssignment(TrackType.NORMAL, "dir/theme.flac");
        assertEquals("Holy \u00b7 theme", SlotSummary.of(scene, EditorEntry.NORMAL));
        assertEquals("Neutral", SlotSummary.of(scene, EditorEntry.ON_DEMAND));
    }
}
