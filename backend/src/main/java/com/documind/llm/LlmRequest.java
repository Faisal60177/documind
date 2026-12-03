package com.documind.llm;

import java.util.List;

/**
 * A request to a chat model. {@code compactMessages} is a smaller prompt for providers with tight
 * token limits (the backup model); when it is empty the full prompt is used.
 */
public record LlmRequest(String systemInstruction, List<LlmMessage> messages, List<LlmMessage> compactMessages) {

    public List<LlmMessage> compact() {
        return compactMessages == null || compactMessages.isEmpty() ? messages : compactMessages;
    }
}
