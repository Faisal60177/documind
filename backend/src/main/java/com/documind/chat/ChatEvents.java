package com.documind.chat;

import com.documind.rag.SourceResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The payloads of the server-sent events a chat turn produces. */
public final class ChatEvents {

    private ChatEvents() {}

    /** Sent first, so the client learns the conversation id of a new chat. */
    public record Meta(UUID conversationId, UUID userMessageId, String title, boolean created) {}

    /** A piece of the answer text. */
    public record Token(String text) {}

    /** Sent last: the saved message, with renumbered citations and the real sources. */
    public record Done(
            UUID messageId,
            MessageStatus status,
            String content,
            List<SourceResponse> sources,
            String provider,
            Instant createdAt) {}

    public record Failure(String message) {}
}
