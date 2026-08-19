package com.insightx.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

// simple RAG (retrieval-augmented-generation) layer on top of postgres + pgvector.
// stores text chunks from uploaded PDFs and finds the most relevant ones for a question.
@Service
public class RagService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EmbeddingService embeddingService;

    public void storeChunks(Long fileId, List<String> chunks) {
        for (String chunk : chunks) {
            List<Double> embedding = embeddingService.embed(chunk);
            String vectorLiteral = toVectorLiteral(embedding);

            jdbcTemplate.update(
                "INSERT INTO doc_embeddings (file_id, chunk_text, embedding) VALUES (?, ?, ?::vector)",
                fileId, chunk, vectorLiteral
            );
        }
    }

    public List<String> searchRelevantChunks(String query, int topK) {
        try {
            List<Double> queryEmbedding = embeddingService.embed(query);
            String vectorLiteral = toVectorLiteral(queryEmbedding);

            // "<=>" is the pgvector cosine distance operator - smaller = more similar
            String sql = "SELECT chunk_text FROM doc_embeddings ORDER BY embedding <=> ?::vector LIMIT ?";
            return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("chunk_text"), vectorLiteral, topK);
        } catch (Exception e) {
            // embeddings API might be unreachable, misconfigured, or there's nothing indexed yet -
            // don't fail the whole chat request over it, just answer without document context
            return List.of();
        }
    }

    private String toVectorLiteral(List<Double> embedding) {
        return "[" + embedding.stream().map(String::valueOf).collect(Collectors.joining(",")) + "]";
    }
}
