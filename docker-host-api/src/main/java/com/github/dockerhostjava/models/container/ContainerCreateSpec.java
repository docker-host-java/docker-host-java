package com.github.dockerhostjava.models.container;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * POST /containers/create 바디. 필요한 필드만 모아둔 축소형이고,
 * null/빈 값은 직렬화에서 빠지므로 daemon 이 기본값을 쓴다.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ContainerCreateSpec(
        @JsonProperty("Image") String image,
        @JsonProperty("Cmd") List<String> cmd,
        @JsonProperty("Env") List<String> env,
        @JsonProperty("WorkingDir") String workingDir,
        @JsonProperty("User") String user,
        @JsonProperty("Entrypoint") List<String> entrypoint,
        @JsonProperty("Tty") Boolean tty,
        @JsonProperty("Labels") java.util.Map<String, String> labels) {

    public ContainerCreateSpec {
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("container image is missing");
        }
    }

    /** image 만 지정한 최소 스펙. */
    public static ContainerCreateSpec of(String image) {
        return new ContainerCreateSpec(image, null, null, null, null, null, null, null);
    }
}
