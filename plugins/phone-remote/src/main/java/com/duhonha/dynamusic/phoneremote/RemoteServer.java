package com.duhonha.dynamusic.phoneremote;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

final class RemoteServer {

    interface Remote {
        String state();

        boolean run(Command command);
    }

    private static final String JSON = "application/json; charset=utf-8";

    private final HttpServer server;
    private final ExecutorService executor;
    private final Supplier<AccessKey> key;
    private final Remote remote;
    private final String page;
    private final String manifest;
    private final Map<String, byte[]> icons;

    private RemoteServer(HttpServer server, Supplier<AccessKey> key, Remote remote) throws IOException {
        this.server = server;
        this.key = key;
        this.remote = remote;
        this.page = text("/phone-remote.html");
        this.manifest = text("/phone-remote.webmanifest");
        this.icons = Map.of(
                "/remote-icon-180.png", bytes("/remote-icon-180.png"),
                "/remote-icon-192.png", bytes("/remote-icon-192.png"),
                "/remote-icon-512.png", bytes("/remote-icon-512.png"));
        this.executor = Executors.newFixedThreadPool(2, task -> {
            Thread thread = new Thread(task, "phone-remote");
            thread.setDaemon(true);
            return thread;
        });
        server.setExecutor(executor);
        server.createContext("/", this::handle);
    }

    static RemoteServer start(int port, Supplier<AccessKey> key, Remote remote) throws IOException {
        HttpServer server;
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
        } catch (BindException busy) {
            server = HttpServer.create(new InetSocketAddress(0), 0);
        }
        RemoteServer remoteServer = new RemoteServer(server, key, remote);
        server.start();
        return remoteServer;
    }

    int port() {
        return server.getAddress().getPort();
    }

    void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            byte[] icon = icons.get(path);
            if (icon != null) {
                send(exchange, 200, "image/png", icon);
                return;
            }
            Map<String, String> query = Query.parse(exchange.getRequestURI().getRawQuery());
            AccessKey current = key.get();
            if (!current.matches(query.get("k"))) {
                send(exchange, 403, "text/plain; charset=utf-8", "This link is no longer valid.");
                return;
            }
            switch (path) {
                case "/" -> send(exchange, 200, "text/html; charset=utf-8", withKey(page, current));
                case "/manifest.webmanifest" ->
                        send(exchange, 200, "application/manifest+json", withKey(manifest, current));
                case "/state" -> send(exchange, 200, JSON, remote.state());
                case "/command" -> command(exchange, query);
                default -> send(exchange, 404, "text/plain; charset=utf-8", "Not found");
            }
        } catch (RuntimeException e) {
            System.err.println("Phone remote request failed: " + e);
        }
    }

    private void command(HttpExchange exchange, Map<String, String> query) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "text/plain; charset=utf-8", "Use POST");
            return;
        }
        boolean done = Command.parse(query.get("do"), query.get("value")).map(remote::run).orElse(false);
        send(exchange, done ? 200 : 400, JSON, remote.state());
    }

    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException {
        send(exchange, status, type, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static String withKey(String template, AccessKey current) {
        return template.replace("{{KEY}}", current.value());
    }

    private static String text(String resource) throws IOException {
        return new String(bytes(resource), StandardCharsets.UTF_8);
    }

    private static byte[] bytes(String resource) throws IOException {
        try (InputStream in = RemoteServer.class.getResourceAsStream(resource)) {
            if (in == null) throw new IOException(resource + " missing");
            return in.readAllBytes();
        }
    }
}
