package com.documind.rag;

import com.documind.documents.ingest.ChunkRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ChunkSearchRepository {

    private static final String SELECT = """
            SELECT c.id, c.document_id, d.filename, c.page, c.page_end, c.content,
                   1 - (c.embedding <=> ?::vector) AS score
              FROM chunks c
              JOIN documents d ON d.id = c.document_id
             WHERE c.user_id = ?
            """;
    private static final String ONLY_DOCUMENTS = "   AND c.document_id = ANY (?::uuid[])\n";
    private static final String ORDER = " ORDER BY c.embedding <=> ?::vector\n LIMIT ?";

    private final JdbcTemplate jdbc;

    public ChunkSearchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Finds the passages closest to the question among this user's documents only, optionally
     * limited to the given documents. Requires pgvector 0.8 or newer: iterative scans keep the user
     * filter from shrinking the result when the index returns other users' rows first.
     */
    @Transactional(readOnly = true)
    public List<RetrievedChunk> search(UUID userId, float[] queryEmbedding, Collection<UUID> documentIds, int limit) {
        jdbc.execute("SET LOCAL hnsw.iterative_scan = strict_order");
        String vector = ChunkRepository.toVectorLiteral(queryEmbedding);

        List<Object> args = new ArrayList<>();
        args.add(vector);
        args.add(userId);
        String sql = SELECT;
        if (documentIds != null && !documentIds.isEmpty()) {
            sql += ONLY_DOCUMENTS;
            args.add(documentIds.stream().map(UUID::toString).collect(Collectors.joining(",", "{", "}")));
        }
        sql += ORDER;
        args.add(vector);
        args.add(limit);
        return jdbc.query(sql, ChunkSearchRepository::map, args.toArray());
    }

    private static RetrievedChunk map(ResultSet rs, int rowNum) throws SQLException {
        return new RetrievedChunk(
                rs.getObject("id", UUID.class),
                rs.getObject("document_id", UUID.class),
                rs.getString("filename"),
                rs.getInt("page"),
                rs.getInt("page_end"),
                rs.getString("content"),
                rs.getDouble("score"));
    }
}
