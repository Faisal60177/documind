package com.documind.chat;

import com.documind.common.Json;
import com.documind.rag.SourceResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageResponse(
        UUID id,
        String role,
        String content,
        MessageStatus status,
        List<SourceResponse> sources,
        Instant createdAt) {

    public static MessageResponse from(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getStatus(),
                sourcesOf(message),
                message.getCreatedAt());
    }

    private static List<SourceResponse> sourcesOf(Message message) {
        String json = message.getSourcesJson();
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return Json.read(json, StoredSources.class).sources();
        } catch (RuntimeException ex) {
            return List.of();
        }
    }
}
