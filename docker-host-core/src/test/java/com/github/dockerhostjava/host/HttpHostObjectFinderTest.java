package com.github.dockerhostjava.host;

import com.github.dockerhostjava.models.container.ContainerInfo;
import com.github.dockerhostjava.models.container.ContainerSummary;
import com.github.dockerhostjava.models.image.ImageSummary;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpHostObjectFinderTest {

    @Test
    void findContainersByNameParsesListIntoSummaries() throws IOException {
        Captured captured = new Captured();
        String body = "[{\"Id\":\"abc\",\"Names\":[\"/web\"],\"Image\":\"nginx:alpine\","
                + "\"Command\":\"nginx -g daemon off;\",\"Created\":1700000000,"
                + "\"State\":\"running\",\"Status\":\"Up 2 hours\"}]";
        HttpServer server = engine("/containers/json", captured, 200, body);
        server.start();
        try {
            HttpHostObject h = host(server).connect();

            Optional<List<ContainerSummary>> result = h.findContainersByName("web");

            assertTrue(result.isPresent());
            assertEquals(1, result.get().size());
            ContainerSummary c = result.get().get(0);
            assertEquals("abc", c.id());
            assertEquals("nginx:alpine", c.image());
            assertEquals("running", c.state());
            assertEquals("GET", captured.method);
            assertEquals("/containers/json", captured.path);
            assertTrue(captured.query.startsWith("all=true&filters="), captured.query);
            assertTrue(captured.query.contains("name"), captured.query);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void findContainersByContainerIdParsesInspectJson() throws IOException {
        Captured captured = new Captured();
        String body = "{\"Id\":\"abc\",\"Name\":\"/web\",\"Image\":\"nginx:alpine\","
                + "\"Created\":\"2026-01-01T00:00:00Z\",\"Path\":\"nginx\","
                + "\"State\":{\"Status\":\"running\",\"Running\":true,\"ExitCode\":0,"
                + "\"StartedAt\":\"2026-01-01T00:00:01Z\",\"FinishedAt\":\"\"}}";
        HttpServer server = engine("/containers/abc/json", captured, 200, body);
        server.start();
        try {
            HttpHostObject h = host(server).connect();

            Optional<ContainerInfo> result = h.findContainersByContainerId("abc");

            assertTrue(result.isPresent());
            assertEquals("abc", result.get().id());
            assertTrue(result.get().state().running());
            assertEquals("/containers/abc/json", captured.path);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void findContainersByContainerIdReturnsEmptyOnMissing() throws IOException {
        Captured captured = new Captured();
        HttpServer server = engine("/containers/ghost/json", captured, 404, "no such container");
        server.start();
        try {
            HttpHostObject h = host(server).connect();

            Optional<ContainerInfo> result = h.findContainersByContainerId("ghost");

            assertFalse(result.isPresent());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void findImagesParsesListIntoSummaries() throws IOException {
        Captured captured = new Captured();
        String body = "[{\"Id\":\"sha256:aaa\",\"RepoTags\":[\"nginx:alpine\"],"
                + "\"Created\":1700000000,\"Size\":1234567}]";
        HttpServer server = engine("/images/json", captured, 200, body);
        server.start();
        try {
            HttpHostObject h = host(server).connect();

            Optional<List<ImageSummary>> result = h.findImages();

            assertTrue(result.isPresent());
            assertEquals(1, result.get().size());
            ImageSummary img = result.get().get(0);
            assertEquals("sha256:aaa", img.id());
            assertEquals(List.of("nginx:alpine"), img.repoTags());
            assertEquals(1234567L, img.size());
            assertEquals("/images/json", captured.path);
        } finally {
            server.stop(0);
        }
    }

    private static HttpHostObject host(HttpServer server) {
        return new HttpHostObject()
                .host("127.0.0.1")
                .port(server.getAddress().getPort());
    }

    private static HttpServer engine(String recordPath, Captured captured, int status, String body)
            throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/_ping", exchange -> write(exchange, 200, "OK"));
        HttpHandler handler = exchange -> {
            captured.method = exchange.getRequestMethod();
            captured.path = exchange.getRequestURI().getPath();
            captured.query = exchange.getRequestURI().getRawQuery();
            write(exchange, status, body);
        };
        server.createContext(recordPath, handler);
        return server;
    }

    private static void write(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static final class Captured {
        private volatile String method;
        private volatile String path;
        private volatile String query;
    }
}
