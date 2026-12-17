package com.duhonha.dynamusic.plugin.api;

public interface DynaPlugin {

    String id();

    String name();

    String description();

    void start(PluginContext context);

    void stop();
}
