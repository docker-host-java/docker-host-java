package com.github.dockerhostjava.models.container;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Docker Engine 의 GET /containers/{id}/json 응답. 핵심 필드만 노출한다. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ContainerInfo(
        @JsonProperty("Id") String id,
        @JsonProperty("Name") String name,
        @JsonProperty("Image") String image,
        @JsonProperty("Created") String createdAt,
        @JsonProperty("Path") String path,
        @JsonProperty("State") StateDetail state) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StateDetail(
            @JsonProperty("Status") String status,
            @JsonProperty("Running") boolean running,
            @JsonProperty("Paused") boolean paused,
            @JsonProperty("Restarting") boolean restarting,
            @JsonProperty("ExitCode") int exitCode,
            @JsonProperty("Error") String error,
            @JsonProperty("StartedAt") String startedAt,
            @JsonProperty("FinishedAt") String finishedAt) {
    }
}
