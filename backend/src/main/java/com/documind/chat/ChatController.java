package com.documind.chat;

import com.documind.common.Json;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;
    private final ChatProperties properties;
    private final ExecutorService chatExecutor;

    public ChatController(
            ChatService chatService, ChatProperties properties, @Qualifier("chatExecutor") ExecutorService chatExecutor) {
        this.chatService = chatService;
        this.properties = properties;
        this.chatExecutor = chatExecutor;
    }

    /** Validation errors happen in prepare(), before the stream starts, and return normal JSON errors. */
    @PostMapping("/stream")
    public SseEmitter stream(@Valid @RequestBody ChatRequest request, @AuthenticationPrincipal Jwt jwt) {
        ChatTurn turn = chatService.prepare(UUID.fromString(jwt.getSubject()), request);

        SseEmitter emitter = new SseEmitter(properties.streamTimeout().toMillis());
        ChatEventSink sink = (event, data) -> {
            try {
                emitter.send(SseEmitter.event().name(event).data(Json.write(data)));
            } catch (IOException | IllegalStateException ex) {
                throw new ClientDisconnectedException(ex);
            }
        };

        chatExecutor.execute(() -> {
            try {
                chatService.stream(turn, sink);
            } finally {
                emitter.complete();
            }
        });
        return emitter;
    }
}
