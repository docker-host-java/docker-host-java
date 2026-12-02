package com.github.dockerhostjava.api.docker;

import com.github.dockerhostjava.models.container.ContainerCreateSpec;
import com.github.dockerhostjava.models.http.HttpMethod;
import com.github.dockerhostjava.models.http.HttpRequest;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Docker Engine 의 컨테이너 엔드포인트용 HttpRequest 조립 유틸. */
public final class ContainerRequests {

    private static final Map<String, String> JSON_HEADERS = Map.of("Content-Type", "application/json");

    private ContainerRequests() {
    }

    /** GET /containers/json — 기본 (실행 중) */
    public static HttpRequest list() {
        return get("/containers/json");
    }

    /** GET /containers/json?all=true&filters=... */
    public static HttpRequest list(boolean all, Map<String, List<String>> filters) {
        StringBuilder path = new StringBuilder("/containers/json");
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

    /** GET /containers/{id}/json */
    public static HttpRequest inspect(String id) {
        return get("/containers/" + requireId(id) + "/json");
    }

    /** POST /containers/create[?name=] + JSON body */
    public static HttpRequest create(ContainerCreateSpec spec, String name) {
        if (spec == null) {
            throw new IllegalArgumentException("container create spec is missing");
        }
        String path = "/containers/create";
        if (name != null && !name.isBlank()) {
            path += "?name=" + PathEncoder.query(name);
        }
        return new HttpRequest(HttpMethod.POST, path, JSON_HEADERS, JsonCodec.encode(spec));
    }

    /** POST /containers/{id}/start */
    public static HttpRequest start(String id) {
        return post("/containers/" + requireId(id) + "/start");
    }

    /** POST /containers/{id}/stop[?t=seconds] */
    public static HttpRequest stop(String id, Duration timeout) {
        return post("/containers/" + requireId(id) + "/stop" + timeoutQuery(timeout));
    }

    /** POST /containers/{id}/restart[?t=seconds] */
    public static HttpRequest restart(String id, Duration timeout) {
        return post("/containers/" + requireId(id) + "/restart" + timeoutQuery(timeout));
    }

    /** POST /containers/{id}/kill[?signal=] */
    public static HttpRequest kill(String id, String signal) {
        String path = "/containers/" + requireId(id) + "/kill";
        if (signal != null && !signal.isBlank()) {
            path += "?signal=" + PathEncoder.query(signal);
        }
        return post(path);
    }

    /** POST /containers/{id}/pause */
    public static HttpRequest pause(String id) {
        return post("/containers/" + requireId(id) + "/pause");
    }

    /** POST /containers/{id}/unpause */
    public static HttpRequest unpause(String id) {
        return post("/containers/" + requireId(id) + "/unpause");
    }

    /** DELETE /containers/{id}[?force=&v=] */
    public static HttpRequest remove(String id, boolean force, boolean removeVolumes) {
        Map<String, String> params = new LinkedHashMap<>();
        if (force) params.put("force", "true");
        if (removeVolumes) params.put("v", "true");
        return new HttpRequest(
                HttpMethod.DELETE,
                "/containers/" + requireId(id) + PathEncoder.queryString(params),
                Map.of(),
                null);
    }

    private static HttpRequest get(String path) {
        return new HttpRequest(HttpMethod.GET, path, Map.of(), null);
    }

    private static HttpRequest post(String path) {
        return new HttpRequest(HttpMethod.POST, path, Map.of(), null);
    }

    private static String timeoutQuery(Duration timeout) {
        if (timeout == null) {
            return "";
        }
        long seconds = timeout.toSeconds();
        if (seconds < 0) {
            throw new IllegalArgumentException("timeout must not be negative: " + timeout);
        }
        return "?t=" + seconds;
    }

    private static String requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("container id is missing");
        }
        return PathEncoder.segment(id);
    }
}
