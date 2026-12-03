package com.documind.chat;

/** The browser closed the stream, for example because the user pressed Stop. */
public class ClientDisconnectedException extends RuntimeException {

    public ClientDisconnectedException(Throwable cause) {
        super(cause);
    }
}
