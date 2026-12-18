package com.duhonha.dynamusic.service.scenefile;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneFormatTest {

    @Test
    void bothExtensionsAreSceneFiles() {
        assertTrue(SceneFormat.hasSceneExtension(new File("a.dynascene.json")));
        assertTrue(SceneFormat.hasSceneExtension(new File("a.DYNASCENE")));
        assertFalse(SceneFormat.hasSceneExtension(new File("a.json")));
        assertFalse(SceneFormat.hasSceneExtension(null));
    }

    @Test
    void nameDropsTheExtension() {
        assertEquals("Boss fight", SceneFormat.nameOf(new File("dir/Boss fight.dynascene.json")));
        assertEquals("Boss", SceneFormat.nameOf(new File("Boss.dynascene")));
    }
}
