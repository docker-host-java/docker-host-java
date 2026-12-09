package com.github.dockerhostjava.models.container;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Docker Engine 의 GET /containers/json 응답 요소. 모르는 필드는 모두 무시한다. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ContainerSummary(
        @JsonProperty("Id") String id,
        @JsonProperty("Names") List<String> names,
        @JsonProperty("Image") String image,
        @JsonProperty("ImageID") String imageId,
        @JsonProperty("Command") String command,
        @JsonProperty("Created") long createdEpochSeconds,
        @JsonProperty("State") String state,
        @JsonProperty("Status") String status) {
}
