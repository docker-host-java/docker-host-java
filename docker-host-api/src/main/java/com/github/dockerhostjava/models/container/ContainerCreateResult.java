package com.github.dockerhostjava.models.container;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** POST /containers/create 응답. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ContainerCreateResult(
        @JsonProperty("Id") String id,
        @JsonProperty("Warnings") List<String> warnings) {
}
