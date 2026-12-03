package com.documind.rag;

import com.documind.common.ApiException;
import com.documind.documents.ingest.GeminiEmbeddingClient;
import com.documind.documents.ingest.IngestionException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Embeds a question and returns the closest passages from the user's documents. */
@Service
public class RetrievalService {

    private final GeminiEmbeddingClient embeddingClient;
    private final ChunkSearchRepository chunkSearch;
    private final RagProperties properties;

    public RetrievalService(
            GeminiEmbeddingClient embeddingClient, ChunkSearchRepository chunkSearch, RagProperties properties) {
        this.embeddingClient = embeddingClient;
        this.chunkSearch = chunkSearch;
        this.properties = properties;
    }

    public List<RetrievedChunk> search(UUID userId, String queryText, Collection<UUID> documentIds) {
        float[] vector;
        try {
            vector = embeddingClient.embedQuery(queryText);
        } catch (IngestionException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        }
        return chunkSearch.search(userId, vector, documentIds, properties.topK());
    }
}
