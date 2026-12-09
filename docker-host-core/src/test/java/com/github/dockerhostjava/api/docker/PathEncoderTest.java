package com.github.dockerhostjava.api.docker;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathEncoderTest {

    @Test
    void segmentKeepsUnreservedUntouched() {
        assertEquals("abc-123_~.foo", PathEncoder.segment("abc-123_~.foo"));
    }

    @Test
    void segmentEncodesSlashAndSpace() {
        assertEquals("a%2Fb%20c", PathEncoder.segment("a/b c"));
    }

    @Test
    void segmentEncodesUtf8() {
        assertEquals("%ED%95%9C", PathEncoder.segment("한"));
    }

    @Test
    void segmentThrowsOnNull() {
        assertThrows(IllegalArgumentException.class, () -> PathEncoder.segment(null));
    }

    @Test
    void queryEncodesSpaceAsPercent20() {
        assertEquals("hello%20world", PathEncoder.query("hello world"));
    }

    @Test
    void queryStringJoinsPairsWithAmpersand() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("force", "true");
        params.put("name", "web 1");
        assertEquals("?force=true&name=web%201", PathEncoder.queryString(params));
    }

    @Test
    void queryStringSkipsNullValues() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("force", null);
        params.put("name", "web");
        assertEquals("?name=web", PathEncoder.queryString(params));
    }

    @Test
    void queryStringIsEmptyWhenAllValuesNull() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("a", null);
        assertEquals("", PathEncoder.queryString(params));
    }

    @Test
    void filtersQueryEncodesJsonBody() {
        Map<String, List<String>> filters = Map.of("name", List.of("web"));
        String q = PathEncoder.filtersQuery(filters);
        assertTrue(q.startsWith("?filters="));
        assertTrue(q.contains("%7B"), q);
        assertTrue(q.contains("%22name%22"), q);
        assertTrue(q.contains("%22web%22"), q);
    }

    @Test
    void filtersQueryIsEmptyWhenMapEmpty() {
        assertEquals("", PathEncoder.filtersQuery(Map.of()));
    }
}
