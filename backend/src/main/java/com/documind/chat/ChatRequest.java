package com.documind.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** {@code conversationId} is empty for a new chat. {@code documentIds} empty means all documents. */
public record ChatRequest(
        UUID conversationId,
        @NotBlank(message = "Type a message first")
        @Size(max = 2000, message = "The message must be at most 2000 characters")
        String message,
        @Size(max = 50, message = "Select at most 50 documents")
        List<UUID> documentIds) {}
