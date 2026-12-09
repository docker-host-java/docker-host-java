package com.github.dockerhostjava.api.docker;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Docker Engine URL path/query 조립을 담당한다. */
public final class PathEncoder {

    private PathEncoder() {
    }

    /** path segment 를 percent-encode 한다. slash 를 포함한 모든 non-unreserved 문자 인코딩. */
    public static String segment(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("path segment is missing");
        }
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (isUnreserved(c)) {
                out.append(c);
            } else {
                for (byte b : String.valueOf(c).getBytes(StandardCharsets.UTF_8)) {
                    out.append('%').append(hex((b >> 4) & 0xF)).append(hex(b & 0xF));
                }
            }
        }
        return out.toString();
    }

    /** query 값 하나를 percent-encode 한다 (space -> %20). */
    public static String query(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("query value is missing");
        }
        return URLEncoder.encode(raw, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** key=value 쌍의 순서 유지 query string 을 만든다. null 값은 건너뛴다. */
    public static String queryString(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>(params.size());
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (e.getValue() == null) {
                continue;
            }
            parts.add(query(e.getKey()) + "=" + query(e.getValue()));
        }
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }

    /**
     * Docker filters 파라미터 를 JSON 으로 조립해 query 로 인코딩한다.
     * 결과: {@code filters=%7B...%7D} 형태. filters 가 비면 빈 문자열을 반환.
     */
    public static String filtersQuery(Map<String, List<String>> filters) {
        if (filters == null || filters.isEmpty()) {
            return "";
        }
        Map<String, List<String>> sorted = new TreeMap<>(filters);
        byte[] json = JsonCodec.encode(sorted);
        return "?filters=" + query(new String(json, StandardCharsets.UTF_8));
    }

    private static boolean isUnreserved(char c) {
        return (c >= 'A' && c <= 'Z')
                || (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9')
                || c == '-' || c == '_' || c == '.' || c == '~';
    }

    private static char hex(int nibble) {
        return (char) (nibble < 10 ? '0' + nibble : 'A' + nibble - 10);
    }
}
