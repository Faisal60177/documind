package com.documind.llm;

import java.util.function.Consumer;

/** A chat model that streams its reply. */
public interface LlmClient {

    /**
     * Streams the reply, passing each piece of text to {@code onToken} as it arrives. An exception
     * thrown by {@code onToken} stops the stream and propagates to the caller.
     *
     * @return the name of the provider that answered
     * @throws LlmException if no reply could be produced
     */
    String stream(LlmRequest request, Consumer<String> onToken);
}
