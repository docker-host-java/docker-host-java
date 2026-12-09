package com.github.dockerhostjava.api.docker;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.List;

/** Docker Engine 응답과 요청 바디를 JSON 으로 변환하는 얇은 Jackson 래퍼. */
public final class JsonCodec {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private JsonCodec() {
    }

    /** 값을 JSON 바이트로 직렬화한다. */
    public static byte[] encode(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "json encode failed: type=" + (value == null ? "null" : value.getClass().getName())
                            + " error=" + e.getMessage(),
                    e);
        }
    }

    /** JSON 문자열을 주어진 타입으로 역직렬화한다. */
    public static <T> T decode(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "json decode failed: type=" + type.getName() + " error=" + e.getMessage(), e);
        }
    }

    /** JSON 배열을 element 타입의 List 로 역직렬화한다. */
    public static <E> List<E> decodeList(String json, Class<E> element) {
        try {
            JavaType type = MAPPER.getTypeFactory().constructCollectionType(List.class, element);
            return MAPPER.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "json decode failed: list<" + element.getName() + "> error=" + e.getMessage(), e);
        }
    }
}
