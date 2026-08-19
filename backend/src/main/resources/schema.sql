-- this runs automatically on startup (spring.sql.init.mode=always)
-- sets up the vector store used for RAG over uploaded PDFs / reports

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS doc_embeddings (
    id SERIAL PRIMARY KEY,
    file_id BIGINT,
    chunk_text TEXT,
    embedding vector(1536),
    created_at TIMESTAMP DEFAULT now()
);
