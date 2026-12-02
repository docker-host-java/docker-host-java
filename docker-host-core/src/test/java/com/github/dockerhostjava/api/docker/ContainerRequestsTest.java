package com.github.dockerhostjava.api.docker;

import com.github.dockerhostjava.models.container.ContainerCreateSpec;
import com.github.dockerhostjava.models.http.HttpMethod;
import com.github.dockerhostjava.models.http.HttpRequest;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerRequestsTest {

    @Test
    void listReturnsGetAtContainersJson() {
        HttpRequest req = ContainerRequests.list();
        assertEquals(HttpMethod.GET, req.method());
        assertEquals("/containers/json", req.path());
        assertNull(req.body());
    }

    @Test
    void listWithAllFlagAppendsQuery() {
        HttpRequest req = ContainerRequests.list(true, Map.of());
        assertEquals("/containers/json?all=true", req.path());
    }

    @Test
    void listWithFiltersEncodesJson() {
        HttpRequest req = ContainerRequests.list(false, Map.of("name", List.of("web")));
        assertTrue(req.path().startsWith("/containers/json?filters="), req.path());
        assertTrue(req.path().contains("%22name%22"), req.path());
    }

    @Test
    void inspectBuildsPathWithId() {
        HttpRequest req = ContainerRequests.inspect("abc123");
        assertEquals(HttpMethod.GET, req.method());
        assertEquals("/containers/abc123/json", req.path());
    }

    @Test
    void createPostsJsonBodyWithContentType() {
        HttpRequest req = ContainerRequests.create(ContainerCreateSpec.of("nginx:alpine"), "web");
        assertEquals(HttpMethod.POST, req.method());
        assertEquals("/containers/create?name=web", req.path());
        assertEquals("application/json", req.headers().get("Content-Type"));
        String body = new String(req.body());
        assertTrue(body.contains("\"Image\":\"nginx:alpine\""), body);
    }

    @Test
    void createWithoutNameOmitsQuery() {
        HttpRequest req = ContainerRequests.create(ContainerCreateSpec.of("nginx"), null);
        assertEquals("/containers/create", req.path());
    }

    @Test
    void startBuildsPostPath() {
        HttpRequest req = ContainerRequests.start("abc");
        assertEquals(HttpMethod.POST, req.method());
        assertEquals("/containers/abc/start", req.path());
        assertNull(req.body());
    }

    @Test
    void stopAppendsTimeoutSeconds() {
        HttpRequest req = ContainerRequests.stop("abc", Duration.ofSeconds(30));
        assertEquals("/containers/abc/stop?t=30", req.path());
    }

    @Test
    void stopWithNullTimeoutOmitsQuery() {
        HttpRequest req = ContainerRequests.stop("abc", null);
        assertEquals("/containers/abc/stop", req.path());
    }

    @Test
    void killAppendsSignal() {
        HttpRequest req = ContainerRequests.kill("abc", "SIGTERM");
        assertEquals("/containers/abc/kill?signal=SIGTERM", req.path());
    }

    @Test
    void pauseAndUnpauseBuildExpectedPaths() {
        assertEquals("/containers/abc/pause", ContainerRequests.pause("abc").path());
        assertEquals("/containers/abc/unpause", ContainerRequests.unpause("abc").path());
    }

    @Test
    void removeAppendsForceAndVolumeFlags() {
        HttpRequest req = ContainerRequests.remove("abc", true, true);
        assertEquals(HttpMethod.DELETE, req.method());
        assertEquals("/containers/abc?force=true&v=true", req.path());
    }

    @Test
    void removeOmitsFalseFlags() {
        HttpRequest req = ContainerRequests.remove("abc", false, false);
        assertEquals("/containers/abc", req.path());
    }

    @Test
    void containerIdIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> ContainerRequests.start(""));
        assertThrows(IllegalArgumentException.class, () -> ContainerRequests.inspect(null));
    }

    @Test
    void containerIdIsPercentEncoded() {
        HttpRequest req = ContainerRequests.inspect("name with space");
        assertEquals("/containers/name%20with%20space/json", req.path());
        assertNotNull(req);
    }
}
