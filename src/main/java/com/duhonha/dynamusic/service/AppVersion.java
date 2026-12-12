package com.duhonha.dynamusic.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppVersion {

    private static final String RESOURCE = "/version.properties";
    private static final String KEY = "version";

    private AppVersion() {
    }

    public static String label() {
        try (InputStream in = AppVersion.class.getResourceAsStream(RESOURCE)) {
            if (in == null) return "";
            Properties properties = new Properties();
            properties.load(in);
            String version = properties.getProperty(KEY, "").strip();
            return version.isEmpty() || version.startsWith("$") ? "" : "v" + version;
        } catch (IOException e) {
            return "";
        }
    }
}
