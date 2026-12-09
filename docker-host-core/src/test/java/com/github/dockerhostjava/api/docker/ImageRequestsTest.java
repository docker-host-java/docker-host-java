package com.github.dockerhostjava.api.docker;

import com.github.dockerhostjava.models.http.HttpMethod;
import com.github.dockerhostjava.models.http.HttpRequest;
import com.github.dockerhostjava.models.shared.ImageRef;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageRequestsTest {

    @Test
    void listBuildsGetAtImagesJson() {
        HttpRequest req = ImageRequests.list();
        assertEquals(HttpMethod.GET, req.method());
        assertEquals("/images/json", req.path());
    }

    @Test
    void inspectUsesImageName() {
        HttpRequest req = ImageRequests.inspect("nginx:alpine");
        assertEquals(HttpMethod.GET, req.method());
        assertEquals("/images/nginx%3Aalpine/json", req.path());
    }

    @Test
    void pullBuildsFromImageAndTagParams() {
        HttpRequest req = ImageRequests.pull(ImageRef.parse("nginx:alpine"), null);
        assertEquals(HttpMethod.POST, req.method());
        assertEquals("/images/create?fromImage=library%2Fnginx&tag=alpine", req.path());
        assertFalse(req.headers().containsKey("X-Registry-Auth"));
        assertNull(req.body());
    }

    @Test
    void pullAttachesRegistryAuthHeaderWhenGiven() {
        HttpRequest req = ImageRequests.pull(ImageRef.parse("private.io/team/app:1"), "eyJ...");
        assertEquals("eyJ...", req.headers().get("X-Registry-Auth"));
        assertTrue(req.path().contains("fromImage=private.io%2Fteam%2Fapp"));
        assertTrue(req.path().contains("tag=1"));
    }

    @Test
    void removeAppendsForceAndNoprune() {
        HttpRequest req = ImageRequests.remove("nginx", true, true);
        assertEquals(HttpMethod.DELETE, req.method());
        assertEquals("/images/nginx?force=true&noprune=true", req.path());
    }

    @Test
    void tagBuildsRepoAndTagParams() {
        HttpRequest req = ImageRequests.tag("abc123", "myrepo/web", "v2");
        assertEquals(HttpMethod.POST, req.method());
        assertEquals("/images/abc123/tag?repo=myrepo%2Fweb&tag=v2", req.path());
    }

    @Test
    void tagOmitsTagParamWhenMissing() {
        HttpRequest req = ImageRequests.tag("abc", "repo", null);
        assertEquals("/images/abc/tag?repo=repo", req.path());
    }

    @Test
    void nameIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> ImageRequests.inspect(""));
        assertThrows(IllegalArgumentException.class, () -> ImageRequests.remove(null, false, false));
    }
}
