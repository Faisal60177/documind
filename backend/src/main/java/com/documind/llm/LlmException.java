package com.documind.llm;

/** A model call failed. The message is safe to show to the end user. */
public class LlmException extends RuntimeException {

    public LlmException(String userMessage) {
        super(userMessage);
    }

    public LlmException(String userMessage, Throwable cause) {
        super(userMessage, cause);
    }
}
