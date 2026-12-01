package com.github.dockerhostjava.connection.HttpConnection.logic;

import com.github.dockerhostjava.models.http.HttpRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

public final class EngineRequestSender {

    private EngineRequestSender() {
    }

    /** HttpRequest 를 HTTP/1.1 로 직렬화해 Docker Engine 으로 보낸다. 응답 본문을 반환한다. */
    public static String send(HttpClient client, URI base, HttpRequest request, Duration timeout) {
        URI uri = base.resolve(request.path());
        java.net.http.HttpRequest.Builder builder = java.net.http.HttpRequest.newBuilder(uri)
                .version(HttpClient.Version.HTTP_1_1)
                .timeout(timeout);
        for (Map.Entry<String, String> header : request.headers().entrySet()) {
            if (isRestricted(header.getKey())) {
                continue;
            }
            builder.header(header.getKey(), header.getValue());
        }
        java.net.http.HttpRequest.BodyPublisher publisher = request.body() == null
                ? java.net.http.HttpRequest.BodyPublishers.noBody()
                : java.net.http.HttpRequest.BodyPublishers.ofByteArray(request.body());
        builder.method(request.method().name(), publisher);

        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String body = response.body() == null ? "" : response.body();
            int status = response.statusCode();
            if (status >= 400) {
                throw new IllegalStateException(
                        "engine command failed: uri=" + uri
                                + " method=" + request.method()
                                + " status=" + status
                                + " body=" + body.trim());
            }
            return body;
        } catch (IllegalStateException e) {
            throw e;
        } catch (IOException e) {
            throw new IllegalStateException(
                    "engine command failed: uri=" + uri
                            + " method=" + request.method()
                            + " error=" + e.getClass().getSimpleName() + ": " + e.getMessage(),
                    e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "engine command interrupted: uri=" + uri + " method=" + request.method(),
                    e);
        }
    }

    private static boolean isRestricted(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.equals("host")
                || n.equals("content-length")
                || n.equals("connection")
                || n.equals("upgrade")
                || n.equals("expect")
                || n.equals("transfer-encoding");
    }
}
