package com.documind.chat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversationDetail(
        UUID id, String title, Instant createdAt, Instant updatedAt, List<MessageResponse> messages) {}
