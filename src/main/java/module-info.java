module com.duhonha.dynamusic {
    requires java.net.http;
    requires jdk.httpserver;

    // Dependencias de JavaFX
    requires transitive javafx.controls;
    requires javafx.fxml;
    requires javafx.media;

    // javax.sound.sampled (usado en ConversorUtils para conversión FLAC y cálculo RMS)
    requires java.desktop;

    // TarsosDSP ya es modular (incluye module-info.class en sus JARs 2.5)
    requires TarsosDSP.core;
    requires TarsosDSP.jvm;

    // jflac-codec: módulo automático en compilación; moditect le agrega module-info en package
    requires jflac.codec;

    // Gson: serialización JSON para persistencia de sesión (G3)
    requires transitive com.google.gson;

    // Punto de entrada de la aplicación (Application.launch lo necesita)
    exports com.duhonha.dynamusic;

    // Reflective access para JavaFX Application en el arranque
    opens com.duhonha.dynamusic to javafx.graphics;

    // Reflective access para inyección FXML (@FXML) en el controlador
    opens com.duhonha.dynamusic.controller to javafx.fxml;

    opens com.duhonha.dynamusic.component to javafx.fxml;

    // Reflective access para Gson sobre el POJO de configuración de sesión
    opens com.duhonha.dynamusic.config to com.google.gson;

    // Reflective access para Gson sobre las POJOs del modelo (Playlist, etc.)
    opens com.duhonha.dynamusic.model to com.google.gson;

    opens com.duhonha.dynamusic.plugin to com.google.gson;

    exports com.duhonha.dynamusic.plugin.api;

    uses com.duhonha.dynamusic.plugin.api.DynaPlugin;
}
