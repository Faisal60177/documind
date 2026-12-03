package com.documind.rag;

import com.documind.common.ApiException;
import com.documind.llm.LlmClient;
import com.documind.llm.LlmException;
import com.documind.llm.LlmMessage;
import com.documind.llm.LlmRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** One-shot question answering (no conversation). Chat uses the same retrieval and prompt. */
@Service
public class AskService {

    private static final int FALLBACK_SOURCES = 3;
    private static final String DEFAULT_NOT_FOUND = "Your documents do not contain an answer to this question.";

    private final RetrievalService retrieval;
    private final LlmClient llm;
    private final RagProperties properties;

    public AskService(RetrievalService retrieval, LlmClient llm, RagProperties properties) {
        this.retrieval = retrieval;
        this.llm = llm;
        this.properties = properties;
    }

    public AskResponse ask(UUID userId, String question) {
        String trimmed = question.strip();

        List<RetrievedChunk> chunks = retrieval.search(userId, trimmed, List.of());
        if (chunks.isEmpty()) {
            return new AskResponse(AnswerStatus.NO_DOCUMENTS, null, List.of());
        }

        List<RetrievedChunk> reduced = chunks.subList(0, Math.min(properties.fallbackTopK(), chunks.size()));
        LlmRequest request = new LlmRequest(
                PromptBuilder.SYSTEM_INSTRUCTION,
                List.of(LlmMessage.user(PromptBuilder.userPrompt(trimmed, chunks))),
                List.of(LlmMessage.user(PromptBuilder.userPrompt(trimmed, reduced))));

        StringBuilder raw = new StringBuilder();
        try {
            llm.stream(request, raw::append);
        } catch (LlmException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        }

        ParsedAnswer parsed = AnswerParser.parse(raw.toString(), chunks.size());
        if (!parsed.found()) {
            String message = parsed.text().isBlank() ? DEFAULT_NOT_FOUND : parsed.text();
            return new AskResponse(AnswerStatus.NOT_FOUND, message, List.of());
        }
        if (parsed.text().isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "The AI model returned an empty answer. Please try again.");
        }

        List<Integer> cited = parsed.citedContextNumbers().isEmpty()
                ? IntStream.rangeClosed(1, Math.min(FALLBACK_SOURCES, chunks.size())).boxed().toList()
                : parsed.citedContextNumbers();
        List<SourceResponse> sources = new ArrayList<>();
        for (int i = 0; i < cited.size(); i++) {
            sources.add(SourceResponse.of(i + 1, chunks.get(cited.get(i) - 1), properties.snippetLength()));
        }
        return new AskResponse(AnswerStatus.ANSWERED, parsed.text(), sources);
    }
}
