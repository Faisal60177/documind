package com.documind.chat;

public enum MessageStatus {
    /** A finished reply, or a user message. */
    COMPLETE,
    /** The documents do not contain the answer. */
    NOT_FOUND,
    /** There was nothing to search. */
    NO_DOCUMENTS,
    /** The reply was stopped part-way, so it may be incomplete. */
    STOPPED
}
