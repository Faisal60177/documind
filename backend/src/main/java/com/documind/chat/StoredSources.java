package com.documind.chat;

import com.documind.rag.SourceResponse;
import java.util.List;

/** The JSON shape saved in the messages table for an answer's sources. */
public record StoredSources(List<SourceResponse> sources) {}
