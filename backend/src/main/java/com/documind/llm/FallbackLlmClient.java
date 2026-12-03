package com.documind.llm;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Gemini first, Groq as the backup. The backup is used only when Gemini fails before it has sent
 * any text, so one answer never mixes two models.
 */
@Primary
@Component
public class FallbackLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(FallbackLlmClient.class);

    private final GeminiLlmClient gemini;
    private final GroqLlmClient groq;

    public FallbackLlmClient(GeminiLlmClient gemini, GroqLlmClient groq) {
        this.gemini = gemini;
        this.groq = groq;
    }

    @Override
    public String stream(LlmRequest request, Consumer<String> onToken) {
        AtomicBoolean emitted = new AtomicBoolean();
        Consumer<String> tracking = token -> {
            emitted.set(true);
            onToken.accept(token);
        };
        try {
            return gemini.stream(request, tracking);
        } catch (LlmException primary) {
            if (emitted.get() || !groq.isConfigured()) {
                throw primary;
            }
            log.warn("Gemini failed ({}); answering with Groq instead", primary.getMessage());
            return groq.stream(new LlmRequest(request.systemInstruction(), request.compact(), null), onToken);
        }
    }
}
