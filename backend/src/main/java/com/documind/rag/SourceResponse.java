package com.documind.rag;

import java.util.UUID;

/** A cited passage. {@code number} matches the [n] marker in the answer text. */
public record SourceResponse(
        int number,
        UUID documentId,
        String filename,
        int page,
        int pageEnd,
        String snippet,
        double score) {

    public static SourceResponse of(int number, RetrievedChunk chunk, int snippetLength) {
        return new SourceResponse(
                number,
                chunk.documentId(),
                chunk.filename(),
                chunk.page(),
                chunk.pageEnd(),
                snippet(chunk.content(), snippetLength),
                Math.round(chunk.score() * 1000.0) / 1000.0);
    }

    private static String snippet(String content, int limit) {
        if (content.length() <= limit) {
            return content;
        }
        int end = Character.isHighSurrogate(content.charAt(limit - 1)) ? limit - 1 : limit;
        return content.substring(0, end).strip() + "…";
    }
}
