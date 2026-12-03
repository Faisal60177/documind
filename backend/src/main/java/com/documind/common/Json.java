package com.documind.common;

import tools.jackson.databind.json.JsonMapper;

/** Small JSON helper. Jackson 3 exceptions are unchecked. */
public final class Json {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {}

    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    public static <T> T read(String json, Class<T> type) {
        return MAPPER.readValue(json, type);
    }
}
