package com.duhonha.dynamusic.library;

import java.nio.file.Path;

public record FileStat(Path path, long size, long modified) {
}
