package com.marianocarrizo.dynamusic.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WindowsCommandLineTest {

    @Test
    void takesTheApplicationArgumentsFromTheEndOfTheCommandLine() {
        List<String> commandLine = List.of("DynaMusic.exe", "C:\\m\\别有世间.flac");

        assertEquals(List.of("C:\\m\\别有世间.flac"),
                WindowsCommandLine.trailing(commandLine, List.of("C:\\m\\????.flac")));
    }

    @Test
    void keepsTheReceivedArgumentsWhenTheCommandLineIsTooShort() {
        List<String> received = List.of("a.flac");

        assertEquals(received, WindowsCommandLine.trailing(List.of("DynaMusic.exe"), received));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void readsTheCommandLineOfThisProcess() throws Throwable {
        assertFalse(WindowsCommandLine.read().isEmpty());
    }
}
