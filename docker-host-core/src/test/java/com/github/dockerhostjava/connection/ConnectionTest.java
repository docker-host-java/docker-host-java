package com.github.dockerhostjava.connection;

import com.github.dockerhostjava.connection.HttpConnection.HttpConnection;
import com.github.dockerhostjava.host.HttpHostObject;
import com.github.dockerhostjava.models.http.HttpMethod;
import com.github.dockerhostjava.models.http.HttpRequest;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectionTest {

    @Test
    void connectSucceedsWhenPingReturnsOk() throws IOException {
        HttpServer server = server("/_ping", 200, "OK");
        server.start();
        try {
            HttpHostObject h = host(server).connect();
            assertNotNull(h.connection());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void connectSucceedsWhenPingBodyHasTrailingNewline() throws IOException {
        HttpServer server = server("/_ping", 200, "OK\n");
        server.start();
        try {
            HttpHostObject h = host(server).connect();
            assertNotNull(h.connection());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void connectFailsWhenPingStatusIsNotOk() throws IOException {
        HttpServer server = server("/_ping", 500, "nope");
        server.start();
        try {
            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> host(server).connect());
            assertTrue(error.getMessage().contains("status=500"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void connectTlsFailsWhenTheHostIsAlreadyPlain() throws IOException {
        HttpServer server = server("/_ping", 200, "OK");
        server.start();
        try {
            HttpHostObject h = host(server).connect();
            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> h.tlsCerts(new TlsCerts()).connect());
            assertTrue(error.getMessage().contains("already connected with other tls settings"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void commandFailsBeforeConnecting() {
        HttpHostObject host = new HttpHostObject().host("127.0.0.1").port(2375);
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> host.command(new HttpRequest(HttpMethod.GET, "/containers/json", Map.of(), null)));
        assertTrue(error.getMessage().contains("docker engine is not connected"));
    }

    @Test
    void commandSendsHttpRequestToTheEngine() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine(captured, 200, "[]");
        server.start();
        try {
            HttpHostObject host = host(server).connect();
            Optional<String> body = host.command(
                    new HttpRequest(HttpMethod.GET, "/containers/json", Map.of("Accept", "application/json"), null));
            assertEquals(Optional.of("[]"), body);
            assertEquals("GET", captured.method);
            assertEquals("/containers/json", captured.path);
            assertEquals(null, captured.query);
            assertEquals("application/json", captured.accept);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void commandForwardsQueryStringInPath() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine(captured, 200, "[]");
        server.start();
        try {
            HttpHostObject host = host(server).connect();
            host.command(new HttpRequest(HttpMethod.GET, "/containers/json?all=true", Map.of(), null));
            assertEquals("/containers/json", captured.path);
            assertEquals("all=true", captured.query);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void commandSendsPostBodyBytesAsIs() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine(captured, 201, "{\"Id\":\"abc\"}");
        server.start();
        try {
            HttpHostObject host = host(server).connect();
            byte[] body = "{\"Image\":\"nginx:latest\"}".getBytes(StandardCharsets.UTF_8);
            Optional<String> response = host.command(new HttpRequest(
                    HttpMethod.POST,
                    "/containers/create",
                    Map.of("Content-Type", "application/json"),
                    body));
            assertEquals(Optional.of("{\"Id\":\"abc\"}"), response);
            assertEquals("POST", captured.method);
            assertEquals("/containers/create", captured.path);
            assertEquals("{\"Image\":\"nginx:latest\"}", captured.body);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void commandIgnoresRestrictedHeaders() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine(captured, 200, "[]");
        server.start();
        try {
            HttpHostObject host = host(server).connect();
            host.command(new HttpRequest(
                    HttpMethod.GET,
                    "/containers/json",
                    Map.of("Host", "attacker", "Content-Length", "999", "Accept", "application/json"),
                    null));
            assertEquals("application/json", captured.accept);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void commandAcceptsNotModifiedFromEngine() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine(captured, 304, "");
        server.start();
        try {
            HttpHostObject host = host(server).connect();
            Optional<String> body = host.command(
                    new HttpRequest(HttpMethod.POST, "/containers/create", Map.of(), null));
            assertEquals(Optional.of(""), body);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void commandFailsWhenEngineReturnsClientError() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine(captured, 404, "no such container");
        server.start();
        try {
            HttpHostObject host = host(server).connect();
            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> host.command(new HttpRequest(HttpMethod.GET, "/containers/json", Map.of(), null)));
            assertTrue(error.getMessage().contains("status=404"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void reconnectKeepsPlainOnTheNewAddress() throws IOException {
        HttpServer first = server("/_ping", 200, "OK");
        Captured captured = new Captured();
        HttpServer second = engine(captured, 200, "[]");
        first.start();
        second.start();
        try {
            HttpHostObject host = host(first).connect();
            HttpConnection before = host.connection();
            HttpConnection after = host.reconnect("127.0.0.1", second.getAddress().getPort()).orElseThrow();
            assertNotSame(before, after);
            assertEquals(
                    Optional.of("[]"),
                    host.command(new HttpRequest(HttpMethod.GET, "/containers/json", Map.of(), null)));
            assertEquals("/containers/json", captured.path);
        } finally {
            first.stop(0);
            second.stop(0);
        }
    }

    private static HttpHostObject host(HttpServer server) {
        return new HttpHostObject()
                .host("127.0.0.1")
                .port(server.getAddress().getPort());
    }

    private static HttpServer server(String path, int status, String body) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(path, exchange -> write(exchange, status, body));
        return server;
    }

    private static HttpServer engine(Captured captured, int status, String body) throws IOException {
        HttpServer server = server("/_ping", 200, "OK");
        server.createContext("/containers/json", exchange -> {
            captured.method = exchange.getRequestMethod();
            captured.path = exchange.getRequestURI().getPath();
            captured.query = exchange.getRequestURI().getRawQuery();
            captured.accept = exchange.getRequestHeaders().getFirst("Accept");
            captured.body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            write(exchange, status, body);
        });
        server.createContext("/containers/create", exchange -> {
            captured.method = exchange.getRequestMethod();
            captured.path = exchange.getRequestURI().getPath();
            captured.query = exchange.getRequestURI().getRawQuery();
            captured.accept = exchange.getRequestHeaders().getFirst("Accept");
            captured.body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            write(exchange, status, body);
        });
        return server;
    }

    private static void write(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static final class Captured {
        private volatile String method;
        private volatile String path;
        private volatile String query;
        private volatile String accept;
        private volatile String body;
    }
}
