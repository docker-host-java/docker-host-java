package com.github.dockerhostjava.api.docker;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonCodecTest {

    record Sample(@JsonProperty("Id") String id, @JsonProperty("Name") String name) {
    }

    @Test
    void encodeWritesPascalCaseFromAnnotatedRecord() {
        byte[] bytes = JsonCodec.encode(new Sample("abc", "web"));
        String json = new String(bytes);
        assertTrue(json.contains("\"Id\":\"abc\""), json);
        assertTrue(json.contains("\"Name\":\"web\""), json);
    }

    @Test
    void decodeReadsAnnotatedFields() {
        Sample s = JsonCodec.decode("{\"Id\":\"abc\",\"Name\":\"web\"}", Sample.class);
        assertEquals("abc", s.id());
        assertEquals("web", s.name());
    }

    @Test
    void decodeIgnoresUnknownProperties() {
        Sample s = JsonCodec.decode("{\"Id\":\"abc\",\"Name\":\"web\",\"Extra\":42}", Sample.class);
        assertEquals("abc", s.id());
    }

    @Test
    void decodeListReturnsElements() {
        List<Sample> list = JsonCodec.decodeList("[{\"Id\":\"a\"},{\"Id\":\"b\"}]", Sample.class);
        assertEquals(2, list.size());
        assertEquals("a", list.get(0).id());
        assertEquals("b", list.get(1).id());
    }

    @Test
    void decodeFailsOnInvalidJsonWithWrappedMessage() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> JsonCodec.decode("not json", Sample.class));
        assertNotNull(e.getCause());
        assertTrue(e.getMessage().contains("json decode failed"));
    }
}
