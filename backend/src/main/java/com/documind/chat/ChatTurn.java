package com.documind.chat;

import com.documind.llm.LlmMessage;
import java.util.List;
import java.util.UUID;

/** Everything needed to answer one message, prepared before streaming starts. */
public record ChatTurn(
        UUID userId,
        UUID conversationId,
        String title,
        boolean created,
        UUID userMessageId,
        String question,
        String retrievalText,
        List<LlmMessage> history,
        List<UUID> documentIds) {}
