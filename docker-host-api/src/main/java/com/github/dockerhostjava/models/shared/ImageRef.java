package com.github.dockerhostjava.models.shared;

import java.util.Objects;

/** Docker 이미지 참조. {@code domain/path:tag} 형태를 파싱/조립한다. */
public final class ImageRef {

    private static final String DEFAULT_DOMAIN = "docker.io";
    private static final String DEFAULT_LIBRARY = "library";
    private static final String DEFAULT_TAG = "latest";

    private final String domain;
    private final String path;
    private final String tag;

    private ImageRef(String domain, String path, String tag) {
        this.domain = domain;
        this.path = path;
        this.tag = tag;
    }

    /** 생략 부분을 docker.io / library / latest 로 채운 ImageRef. */
    public static ImageRef parse(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("image reference is missing");
        }
        String rest = reference;
        String domain = DEFAULT_DOMAIN;
        int slash = rest.indexOf('/');
        if (slash > 0) {
            String head = rest.substring(0, slash);
            if (head.indexOf('.') >= 0 || head.indexOf(':') >= 0 || head.equals("localhost")) {
                domain = head;
                rest = rest.substring(slash + 1);
            }
        }
        String tag = DEFAULT_TAG;
        int colon = rest.lastIndexOf(':');
        int rightSlash = rest.lastIndexOf('/');
        if (colon >= 0 && colon > rightSlash) {
            tag = rest.substring(colon + 1);
            rest = rest.substring(0, colon);
            if (tag.isBlank()) {
                throw new IllegalArgumentException("image tag is blank: " + reference);
            }
        }
        if (rest.isBlank()) {
            throw new IllegalArgumentException("image path is missing: " + reference);
        }
        if (domain.equals(DEFAULT_DOMAIN) && rest.indexOf('/') < 0) {
            rest = DEFAULT_LIBRARY + "/" + rest;
        }
        return new ImageRef(domain, rest, tag);
    }

    public String domain() {
        return domain;
    }

    public String path() {
        return path;
    }

    public String tag() {
        return tag;
    }

    /** daemon 에 넘기는 {@code repository:tag} 포맷 (domain 은 생략 가능 시 뺀다). */
    public String repository() {
        return domain.equals(DEFAULT_DOMAIN) ? path : domain + "/" + path;
    }

    @Override
    public String toString() {
        return repository() + ":" + tag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ImageRef other)) return false;
        return domain.equals(other.domain) && path.equals(other.path) && tag.equals(other.tag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(domain, path, tag);
    }
}
