package com.github.dockerhostjava.models.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImageRefTest {

    @Test
    void parseFillsLibraryAndLatest() {
        ImageRef ref = ImageRef.parse("nginx");
        assertEquals("docker.io", ref.domain());
        assertEquals("library/nginx", ref.path());
        assertEquals("latest", ref.tag());
        assertEquals("library/nginx:latest", ref.toString());
    }

    @Test
    void parseKeepsExplicitTag() {
        ImageRef ref = ImageRef.parse("nginx:alpine");
        assertEquals("alpine", ref.tag());
    }

    @Test
    void parseDetectsPrivateRegistryWithDotInHost() {
        ImageRef ref = ImageRef.parse("registry.internal/team/app:v2");
        assertEquals("registry.internal", ref.domain());
        assertEquals("team/app", ref.path());
        assertEquals("v2", ref.tag());
        assertEquals("registry.internal/team/app", ref.repository());
    }

    @Test
    void parseDetectsPortedRegistry() {
        ImageRef ref = ImageRef.parse("localhost:5000/app");
        assertEquals("localhost:5000", ref.domain());
        assertEquals("app", ref.path());
    }

    @Test
    void parseRejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> ImageRef.parse(""));
    }

    @Test
    void parseRejectsBlankTag() {
        assertThrows(IllegalArgumentException.class, () -> ImageRef.parse("nginx:"));
    }
}
