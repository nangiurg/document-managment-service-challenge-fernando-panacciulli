--The script to initialize the schema was sourced from the Spring Batch Core dependency: org.springframework.batch.core.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE tags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_name VARCHAR(255) NOT NULL,
    document_name VARCHAR(255) NOT NULL,
    minio_path VARCHAR(1000) NOT NULL,
    file_size BIGINT NOT NULL,
    file_type VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE document_tags (
    document_id UUID NOT NULL,
    tag_id UUID NOT NULL,

    PRIMARY KEY (document_id, tag_id),

    CONSTRAINT fk_document
        FOREIGN KEY(document_id)
        REFERENCES documents(id),

    CONSTRAINT fk_tag
        FOREIGN KEY(tag_id)
        REFERENCES tags(id)
);

CREATE INDEX idx_documents_user
ON documents(user_name);

CREATE INDEX idx_documents_name
ON documents(document_name);

CREATE INDEX idx_documents_created_at
ON documents(created_at DESC);

CREATE INDEX idx_tags_name
ON tags(name);