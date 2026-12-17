package com.duhonha.dynamusic.plugin.api;

public record NowPlayingInfo(String title, String detail, String source, boolean playing) {

    public static final NowPlayingInfo NONE = new NowPlayingInfo("", "", "", false);

    public NowPlayingInfo {
        title = title == null ? "" : title;
        detail = detail == null ? "" : detail;
        source = source == null ? "" : source;
    }
}
