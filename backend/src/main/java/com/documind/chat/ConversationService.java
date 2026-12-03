package com.documind.chat;

import com.documind.common.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationService {

    private static final int LIST_LIMIT = 200;

    private final ConversationRepository conversations;
    private final MessageRepository messages;

    public ConversationService(ConversationRepository conversations, MessageRepository messages) {
        this.conversations = conversations;
        this.messages = messages;
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> list(UUID userId) {
        return conversations.findByUserIdOrderByUpdatedAtDesc(userId, PageRequest.of(0, LIST_LIMIT)).stream()
                .map(ConversationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationDetail get(UUID userId, UUID id) {
        Conversation conversation = find(userId, id);
        List<MessageResponse> history = messages.findByConversationIdOrderByCreatedAtAsc(id).stream()
                .map(MessageResponse::from)
                .toList();
        return new ConversationDetail(
                conversation.getId(), conversation.getTitle(), conversation.getCreatedAt(),
                conversation.getUpdatedAt(), history);
    }

    @Transactional
    public ConversationResponse rename(UUID userId, UUID id, String title) {
        Conversation conversation = find(userId, id);
        conversation.rename(title.strip());
        return ConversationResponse.from(conversation);
    }

    public void delete(UUID userId, UUID id) {
        if (conversations.deleteByIdAndUserId(id, userId) == 0) {
            throw notFound();
        }
    }

    private Conversation find(UUID userId, UUID id) {
        return conversations.findByIdAndUserId(id, userId).orElseThrow(ConversationService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Conversation not found");
    }
}
