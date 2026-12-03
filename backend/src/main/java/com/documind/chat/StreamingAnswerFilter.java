package com.documind.chat;

import com.documind.rag.PromptBuilder;

/**
 * Hides the not-found marker from streamed text. The marker may arrive split across several
 * chunks, so the start of the reply is held back until it is clear whether it is the marker.
 */
public final class StreamingAnswerFilter {

    private static final String MARKER = PromptBuilder.NOT_FOUND_MARKER;

    private enum State { UNDECIDED, PASSTHROUGH, NOT_FOUND }

    private State state = State.UNDECIDED;
    private final StringBuilder pending = new StringBuilder();

    /** Returns the text that can be shown now (possibly empty). */
    public String accept(String chunk) {
        if (state != State.UNDECIDED) {
            return chunk;
        }
        pending.append(chunk);
        String candidate = pending.toString().stripLeading();
        if (candidate.startsWith(MARKER)) {
            state = State.NOT_FOUND;
            pending.setLength(0);
            return candidate.substring(MARKER.length()).stripLeading();
        }
        if (MARKER.startsWith(candidate)) {
            return ""; // may still turn out to be the marker
        }
        return release();
    }

    /** Returns any text still held back when the stream ends. */
    public String finish() {
        return state == State.UNDECIDED ? release() : "";
    }

    public boolean isNotFound() {
        return state == State.NOT_FOUND;
    }

    private String release() {
        state = State.PASSTHROUGH;
        String text = pending.toString();
        pending.setLength(0);
        return text;
    }
}
