package com.duhonha.dynamusic.library;

import java.util.List;

public record Artist(String name, List<Album> albums) {
}
