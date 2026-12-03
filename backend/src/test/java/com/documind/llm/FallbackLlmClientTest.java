package com.documind.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class FallbackLlmClientTest {

    private final GeminiLlmClient gemini = mock(GeminiLlmClient.class);
    private final GroqLlmClient groq = mock(GroqLlmClient.class);
    private final FallbackLlmClient client = new FallbackLlmClient(gemini, groq);
    private final LlmRequest request = new LlmRequest(
            "system", List.of(LlmMessage.user("full")), List.of(LlmMessage.user("compact")));
    private final List<String> tokens = new ArrayList<>();

    @Test
    void usesGeminiWhenItWorks() {
        when(gemini.stream(any(), any())).thenReturn("gemini");

        assertThat(client.stream(request, tokens::add)).isEqualTo("gemini");
        verifyNoInteractions(groq);
    }

    @Test
    void fallsBackToGroqWithTheCompactPromptWhenGeminiFailsBeforeAnyText() {
        when(gemini.stream(any(), any())).thenThrow(new LlmException("busy"));
        when(groq.isConfigured()).thenReturn(true);
        when(groq.stream(any(), any())).thenAnswer(invocation -> {
            LlmRequest used = invocation.getArgument(0);
            Consumer<String> sink = invocation.getArgument(1);
            assertThat(used.messages()).containsExactly(LlmMessage.user("compact"));
            sink.accept("backup answer");
            return "groq";
        });

        assertThat(client.stream(request, tokens::add)).isEqualTo("groq");
        assertThat(tokens).containsExactly("backup answer");
    }

    @Test
    void doesNotFallBackOnceTextHasBeenStreamed() {
        when(gemini.stream(any(), any())).thenAnswer(invocation -> {
            Consumer<String> sink = invocation.getArgument(1);
            sink.accept("partial");
            throw new LlmException("dropped");
        });

        assertThatThrownBy(() -> client.stream(request, tokens::add)).isInstanceOf(LlmException.class);
        verify(groq, never()).stream(any(), any());
        assertThat(tokens).containsExactly("partial");
    }

    @Test
    void rethrowsTheGeminiErrorWhenGroqIsNotConfigured() {
        when(gemini.stream(any(), any())).thenThrow(new LlmException("busy"));
        when(groq.isConfigured()).thenReturn(false);

        assertThatThrownBy(() -> client.stream(request, tokens::add)).hasMessage("busy");
        verify(groq, never()).stream(any(), any());
    }
}
