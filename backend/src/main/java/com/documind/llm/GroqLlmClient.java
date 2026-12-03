package com.documind.llm;

import com.documind.common.Json;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Streams answers from Groq (OpenAI-compatible chat completions). Used as the backup model. */
@Component
public class GroqLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GroqLlmClient.class);
    private static final String NAME = "groq";
    private static final String DONE = "[DONE]";

    private final GroqProperties groq;
    private final LlmProperties properties;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GroqLlmClient(GroqProperties groq, LlmProperties properties) {
        this.groq = groq;
        this.properties = properties;
    }

    public boolean isConfigured() {
        return groq.apiKey() != null && !groq.apiKey().isBlank();
    }

    @Override
    public String stream(LlmRequest request, Consumer<String> onToken) {
        if (!isConfigured()) {
            throw new LlmException("The backup AI service is not configured.");
        }
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(groq.baseUrl() + "/chat/completions"))
                .timeout(properties.requestTimeout())
                .header("Authorization", "Bearer " + groq.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(toBody(request))))
                .build();

        try {
            HttpResponse<InputStream> response = http.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() != 200) {
                    log.warn("Groq streaming failed with HTTP {}: {}", response.statusCode(),
                            new String(in.readNBytes(1024), StandardCharsets.UTF_8));
                    throw new LlmException(messageFor(response.statusCode()));
                }
                AtomicBoolean produced = new AtomicBoolean();
                SseReader.forEachData(in, data -> {
                    if (DONE.equals(data)) {
                        return;
                    }
                    String text = textOf(parse(data));
                    if (!text.isEmpty()) {
                        produced.set(true);
                        onToken.accept(text);
                    }
                });
                if (!produced.get()) {
                    throw new LlmException("The AI model could not produce an answer. Try rephrasing the question.");
                }
            }
            return NAME;
        } catch (IOException ex) {
            log.warn("Groq streaming failed: {}", ex.toString());
            throw new LlmException("The AI service could not be reached. Please try again later.", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new LlmException("The request was interrupted. Please try again.", ex);
        }
    }

    private GroqRequest toBody(LlmRequest request) {
        List<GroqMessage> messages = new ArrayList<>();
        messages.add(new GroqMessage("system", request.systemInstruction()));
        for (LlmMessage message : request.messages()) {
            messages.add(new GroqMessage(
                    message.role() == LlmMessage.Role.USER ? "user" : "assistant", message.text()));
        }
        String effort = groq.reasoningEffort() == null || groq.reasoningEffort().isBlank()
                ? null
                : groq.reasoningEffort().strip();
        return new GroqRequest(
                groq.model(), messages, true, groq.maxTokens(), effort, effort == null ? null : Boolean.FALSE);
    }

    private static Chunk parse(String data) {
        try {
            return Json.read(data, Chunk.class);
        } catch (RuntimeException ex) {
            throw new LlmException("The AI service returned an unexpected response.", ex);
        }
    }

    private static String textOf(Chunk chunk) {
        if (chunk == null || chunk.choices() == null || chunk.choices().isEmpty()) {
            return "";
        }
        Delta delta = chunk.choices().getFirst().delta();
        return delta == null || delta.content() == null ? "" : delta.content();
    }

    private static String messageFor(int status) {
        if (status == 429 || status == 413) {
            return "The AI services are busy right now. Please try again in a minute.";
        }
        if (status >= 400 && status < 500) {
            return "The backup AI service rejected the request. Please contact the administrator.";
        }
        return "The AI service is temporarily unavailable. Please try again later.";
    }

    record GroqMessage(String role, String content) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record GroqRequest(
            String model,
            List<GroqMessage> messages,
            boolean stream,
            @JsonProperty("max_completion_tokens") int maxCompletionTokens,
            @JsonProperty("reasoning_effort") String reasoningEffort,
            @JsonProperty("include_reasoning") Boolean includeReasoning) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Delta(String content) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Delta delta) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Chunk(List<Choice> choices) {}
}
