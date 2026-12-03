package com.documind.llm;

import com.documind.common.Json;
import com.documind.documents.ingest.GeminiProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Streams answers from a Gemini model (streamGenerateContent with server-sent events). */
@Component
public class GeminiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiLlmClient.class);
    private static final String NAME = "gemini";
    private static final String EMPTY_MESSAGE = "The AI model could not produce an answer. Try rephrasing the question.";

    private final GeminiProperties gemini;
    private final LlmProperties properties;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GeminiLlmClient(GeminiProperties gemini, LlmProperties properties) {
        this.gemini = gemini;
        this.properties = properties;
    }

    @Override
    public String stream(LlmRequest request, Consumer<String> onToken) {
        if (gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            log.error("GEMINI_API_KEY is not configured");
            throw new LlmException("Answers are not available right now. Please try again later.");
        }
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(
                        gemini.baseUrl() + "/models/" + properties.geminiModel() + ":streamGenerateContent?alt=sse"))
                .timeout(properties.requestTimeout())
                .header("x-goog-api-key", gemini.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(toBody(request))))
                .build();

        try {
            HttpResponse<InputStream> response = http.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() != 200) {
                    log.warn("Gemini streaming failed with HTTP {}: {}", response.statusCode(),
                            new String(in.readNBytes(1024), StandardCharsets.UTF_8));
                    throw new LlmException(messageFor(response.statusCode()));
                }
                AtomicBoolean produced = new AtomicBoolean();
                SseReader.forEachData(in, data -> {
                    String text = textOf(parse(data));
                    if (!text.isEmpty()) {
                        produced.set(true);
                        onToken.accept(text);
                    }
                });
                if (!produced.get()) {
                    log.warn("Gemini returned no text (the reply may have been blocked)");
                    throw new LlmException(EMPTY_MESSAGE);
                }
            }
            return NAME;
        } catch (IOException ex) {
            log.warn("Gemini streaming failed: {}", ex.toString());
            throw new LlmException("The AI service could not be reached. Please try again later.", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new LlmException("The request was interrupted. Please try again.", ex);
        }
    }

    private GenerateRequest toBody(LlmRequest request) {
        List<Content> contents = request.messages().stream()
                .map(message -> new Content(
                        message.role() == LlmMessage.Role.USER ? "user" : "model",
                        List.of(new Part(message.text()))))
                .toList();
        String level = properties.thinkingLevel();
        ThinkingConfig thinking = level == null || level.isBlank() ? null : new ThinkingConfig(level.strip());
        return new GenerateRequest(
                new Content(null, List.of(new Part(request.systemInstruction()))),
                contents,
                new GenerationConfig(properties.maxOutputTokens(), thinking));
    }

    private static StreamChunk parse(String data) {
        try {
            return Json.read(data, StreamChunk.class);
        } catch (RuntimeException ex) {
            throw new LlmException("The AI service returned an unexpected response.", ex);
        }
    }

    private static String textOf(StreamChunk chunk) {
        if (chunk == null || chunk.candidates() == null || chunk.candidates().isEmpty()) {
            return "";
        }
        Candidate candidate = chunk.candidates().getFirst();
        if (candidate.content() == null || candidate.content().parts() == null) {
            return "";
        }
        return candidate.content().parts().stream()
                .filter(part -> part.text() != null && !Boolean.TRUE.equals(part.thought()))
                .map(ResponsePart::text)
                .collect(Collectors.joining());
    }

    private static String messageFor(int status) {
        if (status == 429) {
            return "The AI service is busy (rate limit reached). Please try again in a minute.";
        }
        if (status >= 400 && status < 500) {
            return "The AI service rejected the request. Please contact the administrator.";
        }
        return "The AI service is temporarily unavailable. Please try again later.";
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Part(String text) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Content(String role, List<Part> parts) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record ThinkingConfig(String thinkingLevel) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record GenerationConfig(int maxOutputTokens, ThinkingConfig thinkingConfig) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record GenerateRequest(Content systemInstruction, List<Content> contents, GenerationConfig generationConfig) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ResponsePart(String text, Boolean thought) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ResponseContent(List<ResponsePart> parts) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidate(ResponseContent content, String finishReason) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record StreamChunk(List<Candidate> candidates) {}
}
