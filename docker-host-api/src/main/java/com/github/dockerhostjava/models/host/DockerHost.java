package com.github.dockerhostjava.models.host;

import com.github.dockerhostjava.models.container.ContainerInfo;
import com.github.dockerhostjava.models.container.ContainerSummary;
import com.github.dockerhostjava.models.http.HttpRequest;
import com.github.dockerhostjava.models.image.ImageSummary;

import java.util.List;
import java.util.Optional;

public interface DockerHost {

    /**
     * 전송 수단(TCP/TLS, Unix 도메인 소켓, SSH, Named Pipe)과 무관하게
     * 같은 HTTP/1.1 요청을 그대로 받아 Docker Engine에 전달하고 응답 본문을 반환한다.
     */
    Optional<String> command(HttpRequest request);

    /** 주어진 이름과 매칭되는 컨테이너 목록. 없으면 비어있는 리스트를 감싼 Optional. */
    Optional<List<ContainerSummary>> findContainersByName(String name);

    /** 컨테이너 id 로 inspect. 존재하지 않으면 Optional.empty(). */
    Optional<ContainerInfo> findContainersByContainerId(String containerId);

    /** 엔진에 설치된 이미지 목록. */
    Optional<List<ImageSummary>> findImages();
}
