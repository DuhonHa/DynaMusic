package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.PluginApi;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginManifestTest {

    private static PluginManifest parse(String json) throws PluginException {
        return PluginManifest.parse(new StringReader(json));
    }

    @Test
    void readsAllFields() throws PluginException {
        PluginManifest manifest = parse("{\"id\":\"dice-roller\",\"name\":\" Dice roller \",\"version\":\"0.3\","
                + "\"author\":\"Someone\",\"api\":1,\"description\":\"Rolls dice\"}");
        assertEquals("dice-roller", manifest.id());
        assertEquals("Dice roller", manifest.name());
        assertEquals(new PluginInfo("dice-roller", "Dice roller", "Rolls dice", "0.3", "Someone"), manifest.info());
    }

    @Test
    void optionalFieldsDefaultToEmpty() throws PluginException {
        PluginManifest manifest = parse("{\"id\":\"ab\",\"name\":\"A\",\"api\":1}");
        assertEquals("", manifest.version());
        assertEquals("", manifest.author());
        assertEquals("", manifest.description());
    }

    @Test
    void rejectsBadIds() {
        assertThrows(PluginException.class, () -> parse("{\"id\":\"Bad Id\",\"name\":\"A\",\"api\":1}"));
        assertThrows(PluginException.class, () -> parse("{\"id\":\"../x\",\"name\":\"A\",\"api\":1}"));
        assertThrows(PluginException.class, () -> parse("{\"name\":\"A\",\"api\":1}"));
    }

    @Test
    void rejectsMissingNameOrApi() {
        assertThrows(PluginException.class, () -> parse("{\"id\":\"ab\",\"api\":1}"));
        assertThrows(PluginException.class, () -> parse("{\"id\":\"ab\",\"name\":\"A\"}"));
        assertThrows(PluginException.class, () -> parse("not json"));
        assertThrows(PluginException.class, () -> parse(""));
    }

    @Test
    void rejectsNewerApiWithAClearMessage() {
        PluginException error = assertThrows(PluginException.class,
                () -> parse("{\"id\":\"ab\",\"name\":\"Future\",\"api\":" + (PluginApi.VERSION + 1) + "}"));
        assertTrue(error.getMessage().contains("newer DynaMusic"));
    }
}
