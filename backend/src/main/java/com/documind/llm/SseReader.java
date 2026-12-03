package com.documind.llm;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/** Reads the {@code data:} payloads of a server-sent event stream, line by line. */
final class SseReader {

    private SseReader() {}

    static void forEachData(InputStream in, Consumer<String> handler) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.startsWith("data:")) {
                continue;
            }
            String data = line.substring(5).strip();
            if (!data.isEmpty()) {
                handler.accept(data);
            }
        }
    }
}
