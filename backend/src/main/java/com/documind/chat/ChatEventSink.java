package com.documind.chat;

/** Receives the events of a chat turn. Throws {@link ClientDisconnectedException} if the client left. */
public interface ChatEventSink {

    void send(String event, Object data);
}
