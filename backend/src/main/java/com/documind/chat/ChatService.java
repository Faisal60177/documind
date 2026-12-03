package com.documind.chat;

import com.documind.common.ApiException;
import com.documind.common.Json;
import com.documind.llm.LlmClient;
import com.documind.llm.LlmException;
import com.documind.llm.LlmMessage;
import com.documind.llm.LlmRequest;
import com.documind.rag.AnswerParser;
import com.documind.rag.ParsedAnswer;
import com.documind.rag.PromptBuilder;
import com.documind.rag.RagProperties;
import com.documind.rag.RetrievalService;
import com.documind.rag.RetrievedChunk;
import com.documind.rag.SourceResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Runs one chat turn: save the question, find passages, stream the answer, save the reply.
 * {@link #prepare} runs before the stream starts, so its errors become normal HTTP errors.
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final Pattern CITATION = Pattern.compile("\\s*\\[\\d{1,3}(?:\\s*,\\s*\\d{1,3})*\\]");
    private static final String DEFAULT_NOT_FOUND = "Your documents do not contain an answer to this question.";
    private static final int FALLBACK_SOURCES = 3;

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final RetrievalService retrieval;
    private final LlmClient llm;
    private final ChatProperties properties;
    private final RagProperties rag;

    public ChatService(
            ConversationRepository conversations,
            MessageRepository messages,
            RetrievalService retrieval,
            LlmClient llm,
            ChatProperties properties,
            RagProperties rag) {
        this.conversations = conversations;
        this.messages = messages;
        this.retrieval = retrieval;
        this.llm = llm;
        this.properties = properties;
        this.rag = rag;
    }

    public ChatTurn prepare(UUID userId, ChatRequest request) {
        String question = request.message().strip();
        if (question.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Type a message first");
        }

        Conversation conversation;
        boolean created = request.conversationId() == null;
        List<Message> recent;
        if (created) {
            conversation = conversations.save(new Conversation(userId, titleFrom(question)));
            recent = List.of();
        } else {
            conversation = conversations.findByIdAndUserId(request.conversationId(), userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
            recent = recentMessages(conversation.getId());
        }

        Message saved = messages.save(
                new Message(conversation.getId(), Message.ROLE_USER, question, MessageStatus.COMPLETE, null));
        conversations.touch(conversation.getId(), Instant.now());

        List<UUID> documentIds = request.documentIds() == null
                ? List.of()
                : request.documentIds().stream().filter(Objects::nonNull).distinct().toList();
        return new ChatTurn(
                userId,
                conversation.getId(),
                conversation.getTitle(),
                created,
                saved.getId(),
                question,
                retrievalText(question, recent),
                history(recent),
                documentIds);
    }

    public void stream(ChatTurn turn, ChatEventSink sink) {
        StringBuilder raw = new StringBuilder();
        StringBuilder shown = new StringBuilder();
        List<RetrievedChunk> chunks = List.of();
        boolean persisted = false;
        try {
            sink.send("meta", new ChatEvents.Meta(turn.conversationId(), turn.userMessageId(), turn.title(), turn.created()));

            chunks = retrieval.search(turn.userId(), turn.retrievalText(), turn.documentIds());
            if (chunks.isEmpty()) {
                Message saved = saveAssistant(turn, "", MessageStatus.NO_DOCUMENTS, List.of());
                persisted = true;
                sink.send("done", done(saved, List.of(), null));
                return;
            }

            StreamingAnswerFilter filter = new StreamingAnswerFilter();
            String provider = llm.stream(buildRequest(turn, chunks), token -> {
                raw.append(token);
                emit(sink, shown, filter.accept(token));
            });
            emit(sink, shown, filter.finish());

            Outcome outcome = interpret(raw.toString(), chunks, true);
            Message saved = saveAssistant(turn, outcome.content(), outcome.status(), outcome.sources());
            persisted = true;
            sink.send("done", done(saved, outcome.sources(), provider));
        } catch (ClientDisconnectedException ex) {
            log.debug("Client left conversation {}", turn.conversationId());
            if (!persisted) {
                keepPartialOrRollback(turn, raw, shown, chunks);
            }
        } catch (ApiException | LlmException ex) {
            log.warn("Chat turn failed: {}", ex.getMessage());
            if (!persisted) {
                keepPartialOrRollback(turn, raw, shown, chunks);
            }
            sendQuietly(sink, ex.getMessage());
        } catch (RuntimeException ex) {
            log.error("Unexpected failure in conversation {}", turn.conversationId(), ex);
            if (!persisted) {
                keepPartialOrRollback(turn, raw, shown, chunks);
            }
            sendQuietly(sink, "Something went wrong. Please try again.");
        }
    }

    private LlmRequest buildRequest(ChatTurn turn, List<RetrievedChunk> chunks) {
        List<LlmMessage> full = new ArrayList<>(turn.history());
        full.add(LlmMessage.user(PromptBuilder.userPrompt(turn.question(), chunks)));

        List<RetrievedChunk> reduced = chunks.subList(0, Math.min(rag.fallbackTopK(), chunks.size()));
        List<LlmMessage> history = turn.history();
        List<LlmMessage> compact = new ArrayList<>(
                history.size() <= 2 ? history : history.subList(history.size() - 2, history.size()));
        compact.add(LlmMessage.user(PromptBuilder.userPrompt(turn.question(), reduced)));

        return new LlmRequest(PromptBuilder.SYSTEM_INSTRUCTION, full, compact);
    }

    private Outcome interpret(String raw, List<RetrievedChunk> chunks, boolean complete) {
        ParsedAnswer parsed = AnswerParser.parse(raw, chunks.size());
        if (!parsed.found()) {
            String message = parsed.text().isBlank() ? DEFAULT_NOT_FOUND : parsed.text();
            return new Outcome(message, MessageStatus.NOT_FOUND, List.of());
        }
        if (parsed.text().isBlank()) {
            throw new LlmException("The AI model returned an empty answer. Please try again.");
        }
        List<Integer> cited = parsed.citedContextNumbers();
        if (cited.isEmpty() && complete) {
            cited = IntStream.rangeClosed(1, Math.min(FALLBACK_SOURCES, chunks.size())).boxed().toList();
        }
        List<SourceResponse> sources = new ArrayList<>();
        for (int i = 0; i < cited.size(); i++) {
            sources.add(SourceResponse.of(i + 1, chunks.get(cited.get(i) - 1), rag.snippetLength()));
        }
        return new Outcome(parsed.text(), complete ? MessageStatus.COMPLETE : MessageStatus.STOPPED, sources);
    }

    private Message saveAssistant(ChatTurn turn, String content, MessageStatus status, List<SourceResponse> sources) {
        String json = sources.isEmpty() ? null : Json.write(new StoredSources(sources));
        Message saved = messages.save(new Message(turn.conversationId(), Message.ROLE_ASSISTANT, content, status, json));
        conversations.touch(turn.conversationId(), Instant.now());
        return saved;
    }

    /** Keeps what was generated so far as a STOPPED reply, or removes the turn if nothing was shown. */
    private void keepPartialOrRollback(
            ChatTurn turn, StringBuilder raw, StringBuilder shown, List<RetrievedChunk> chunks) {
        try {
            if (shown.toString().isBlank() || chunks.isEmpty()) {
                rollback(turn);
                return;
            }
            Outcome partial = interpret(raw.toString(), chunks, false);
            saveAssistant(turn, partial.content(), partial.status(), partial.sources());
        } catch (RuntimeException ex) {
            log.warn("Could not keep the partial answer: {}", ex.getMessage());
            rollback(turn);
        }
    }

    private void rollback(ChatTurn turn) {
        try {
            messages.deleteById(turn.userMessageId());
            if (turn.created()) {
                conversations.deleteById(turn.conversationId());
            }
        } catch (RuntimeException ex) {
            log.warn("Could not roll back conversation {}: {}", turn.conversationId(), ex.getMessage());
        }
    }

    private static ChatEvents.Done done(Message saved, List<SourceResponse> sources, String provider) {
        return new ChatEvents.Done(
                saved.getId(), saved.getStatus(), saved.getContent(), sources, provider, saved.getCreatedAt());
    }

    private static void emit(ChatEventSink sink, StringBuilder shown, String text) {
        if (!text.isEmpty()) {
            shown.append(text);
            sink.send("token", new ChatEvents.Token(text));
        }
    }

    private static void sendQuietly(ChatEventSink sink, String message) {
        try {
            sink.send("error", new ChatEvents.Failure(message));
        } catch (ClientDisconnectedException ignored) {
            // nobody is listening any more
        }
    }

    private List<Message> recentMessages(UUID conversationId) {
        List<Message> newestFirst = new ArrayList<>(messages.findByConversationIdOrderByCreatedAtDesc(
                conversationId, PageRequest.of(0, properties.historyMessages())));
        Collections.reverse(newestFirst);
        return newestFirst;
    }

    /** Pairs of question and answer. Citation markers are removed so old numbers are not reused. */
    private static List<LlmMessage> history(List<Message> chronological) {
        List<LlmMessage> history = new ArrayList<>();
        for (int i = 0; i < chronological.size() - 1; i++) {
            Message question = chronological.get(i);
            Message reply = chronological.get(i + 1);
            boolean pair = Message.ROLE_USER.equals(question.getRole())
                    && Message.ROLE_ASSISTANT.equals(reply.getRole())
                    && reply.getStatus() != MessageStatus.NO_DOCUMENTS
                    && !reply.getContent().isBlank();
            if (pair) {
                history.add(LlmMessage.user(question.getContent()));
                history.add(LlmMessage.assistant(CITATION.matcher(reply.getContent()).replaceAll("").strip()));
                i++;
            }
        }
        return history;
    }

    /** Short follow-ups like "and its advantages?" are searched together with the previous question. */
    private String retrievalText(String question, List<Message> recent) {
        if (question.length() > properties.followUpMaxLength()) {
            return question;
        }
        for (int i = recent.size() - 1; i >= 0; i--) {
            if (Message.ROLE_USER.equals(recent.get(i).getRole())) {
                return recent.get(i).getContent() + "\n" + question;
            }
        }
        return question;
    }

    private String titleFrom(String question) {
        String single = question.replaceAll("\\s+", " ").strip();
        int max = properties.titleLength();
        if (single.length() <= max) {
            return single;
        }
        int cut = single.lastIndexOf(' ', max);
        if (cut < max / 2) {
            cut = max;
        }
        if (Character.isHighSurrogate(single.charAt(cut - 1))) {
            cut--;
        }
        return single.substring(0, cut).strip() + "…";
    }

    private record Outcome(String content, MessageStatus status, List<SourceResponse> sources) {}
}
