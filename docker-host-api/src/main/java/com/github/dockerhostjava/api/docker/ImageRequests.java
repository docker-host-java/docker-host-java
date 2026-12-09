package com.github.dockerhostjava.api.docker;

import com.github.dockerhostjava.models.http.HttpMethod;
import com.github.dockerhostjava.models.http.HttpRequest;
import com.github.dockerhostjava.models.shared.ImageRef;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Docker Engine 의 이미지 엔드포인트용 HttpRequest 조립 유틸. */
public final class ImageRequests {

    private ImageRequests() {
    }

    /** GET /images/json */
    public static HttpRequest list() {
        return get("/images/json");
    }

    /** GET /images/json?all=true&filters=... */
    public static HttpRequest list(boolean all, Map<String, List<String>> filters) {
        StringBuilder path = new StringBuilder("/images/json");
        String filtersQ = PathEncoder.filtersQuery(filters);
        if (all) {
            path.append("?all=true");
            if (!filtersQ.isEmpty()) {
                path.append("&filters=").append(filtersQ.substring("?filters=".length()));
            }
        } else if (!filtersQ.isEmpty()) {
            path.append(filtersQ);
        }
        return get(path.toString());
    }

    /** GET /images/{name}/json */
    public static HttpRequest inspect(String name) {
        return get("/images/" + requireName(name) + "/json");
    }

    /**
     * POST /images/create?fromImage=...&tag=... — pull.
     * 응답은 JSON-Lines 진행 스트림이지만 현재 transport 는 전체 바디로 모아 반환한다.
     */
    public static HttpRequest pull(ImageRef ref, String registryAuthBase64) {
        if (ref == null) {
            throw new IllegalArgumentException("image reference is missing");
        }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("fromImage", ref.repository());
        params.put("tag", ref.tag());
        Map<String, String> headers = registryAuthBase64 == null || registryAuthBase64.isBlank()
                ? Map.of()
                : Map.of("X-Registry-Auth", registryAuthBase64);
        return new HttpRequest(
                HttpMethod.POST,
                "/images/create" + PathEncoder.queryString(params),
                headers,
                null);
    }

    /** DELETE /images/{name}[?force=&noprune=] */
    public static HttpRequest remove(String name, boolean force, boolean noPrune) {
        Map<String, String> params = new LinkedHashMap<>();
        if (force) params.put("force", "true");
        if (noPrune) params.put("noprune", "true");
        return new HttpRequest(
                HttpMethod.DELETE,
                "/images/" + requireName(name) + PathEncoder.queryString(params),
                Map.of(),
                null);
    }

    /** POST /images/{name}/tag?repo=&tag= */
    public static HttpRequest tag(String name, String repo, String tag) {
        if (repo == null || repo.isBlank()) {
            throw new IllegalArgumentException("tag repo is missing");
        }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("repo", repo);
        if (tag != null && !tag.isBlank()) {
            params.put("tag", tag);
        }
        return new HttpRequest(
                HttpMethod.POST,
                "/images/" + requireName(name) + "/tag" + PathEncoder.queryString(params),
                Map.of(),
                null);
    }

    private static HttpRequest get(String path) {
        return new HttpRequest(HttpMethod.GET, path, Map.of(), null);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("image name is missing");
        }
        return PathEncoder.segment(name);
    }
}
