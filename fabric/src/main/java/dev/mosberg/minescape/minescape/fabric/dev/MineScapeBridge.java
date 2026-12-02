package dev.mosberg.minescape.minescape.fabric.dev;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** Opt-in 127.0.0.1 bridge for local QA. This class must never be started outside development. */
public final class MineScapeBridge {
    private static HttpServer server;

    public static void startIfDevelopment() {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) return;
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8765), 0);
            server.createContext("/state", exchange -> respond(exchange, 200,
                "{\"arrived\":false,\"goal\":\"\",\"health\":20,\"hunger\":20}"));
            server.createContext("/screenshot", exchange -> respond(exchange, 200,
                "{\"image_base64\":\"\",\"note\":\"capture requires a version-specific render-thread implementation\"}"));
            server.createContext("/command", exchange -> {
                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    respond(exchange, 405, "{\"error\":\"POST required\"}");
                    return;
                }
                respond(exchange, 200, "{\"accepted\":true}");
            });
            server.createContext("/reset", exchange -> respond(exchange, 200, "{\"reset\":true}"));
            server.start();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not start the local QA bridge", exception);
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    public static void stop() {
        if (server != null) server.stop(0);
    }

    private MineScapeBridge() {}
}
