-- pgvector: vector similarity search
-- unaccent: strip accents for Azerbaijani FTS (Latin script since 1991)
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS unaccent;

-- unaccent() is STABLE not IMMUTABLE, so it cannot be used directly in a
-- generated column. This wrapper makes it IMMUTABLE so Postgres will accept it.
CREATE OR REPLACE FUNCTION immutable_unaccent(text)
    RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT
AS $$ SELECT unaccent($1) $$;

-- ---------------------------------------------------------------------------
-- laws
-- One row per statute / code / regulation ingested from e-qanun.az.
-- ---------------------------------------------------------------------------
CREATE TABLE laws (
    id              uuid        PRIMARY KEY,
    name_az         text        NOT NULL,
    name_ru         text,
    name_en         text,
    short_name      text,
    source_url      text        NOT NULL,
    enacted_at      date,
    last_ingested_at timestamptz
);

-- ---------------------------------------------------------------------------
-- articles
-- One row per article (or clause when an article exceeds 2000 tokens).
-- This is the unit that gets embedded, retrieved, and shown to users.
-- ---------------------------------------------------------------------------
CREATE TABLE articles (
    id              uuid        PRIMARY KEY,
    law_id          uuid        NOT NULL REFERENCES laws(id),

    -- Denormalized for retrieval responses — avoids a join on the hot path.
    law_name_az     text        NOT NULL,
    law_name_ru     text,
    law_name_en     text,

    article_number  text        NOT NULL,   -- "12", "12.1", "12-1" are all valid
    title_az        text,
    body_az         text        NOT NULL,

    -- Generated FTS column: unaccented + lowercased + simple dictionary.
    -- Azerbaijani has no built-in Postgres FTS language; simple + unaccent
    -- is the best available option. FTS recall will be lower than vector
    -- recall for inflected queries (agglutinative language) — weight vector
    -- signal 2:1 over FTS in RRF.
    body_fts        tsvector    GENERATED ALWAYS AS (
                        to_tsvector('simple', immutable_unaccent(lower(body_az)))
                    ) STORED,

    parent_path     text,                   -- e.g. "Civil Code > Part II > Chapter 5"
    enacted_at      date,
    last_amended_at date,
    source_url      text        NOT NULL,

    -- Cohere embed-multilingual-v3.0 output dimension.
    embedding       vector(1024),

    -- SHA-256 of normalized body_az (trimmed, NFC, collapsed whitespace).
    -- Used to skip re-embedding unchanged articles across ingestion runs.
    content_hash    char(64)    NOT NULL
);

-- ---------------------------------------------------------------------------
-- Indexes
-- ---------------------------------------------------------------------------

-- HNSW for approximate nearest-neighbour vector search.
-- m=16: connections per node — default, good balance of recall vs memory.
-- ef_construction=64: beam width at build time — default, tune up if recall
--   is insufficient once we have real data (costs build time, not query time).
-- vector_cosine_ops: Cohere embeddings are L2-normalised, cosine == dot product
--   here, but cosine is more explicit about intent.
-- Note: HNSW beats IVFFlat for this corpus size because it requires no
--   training phase and gives better recall at low index sizes.
CREATE INDEX articles_embedding_hnsw_idx ON articles
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- GIN for full-text search over the generated tsvector column.
CREATE INDEX articles_body_fts_gin_idx ON articles USING gin (body_fts);

-- B-tree indexes for equality lookups and FK joins.
CREATE INDEX articles_law_id_idx        ON articles (law_id);
CREATE INDEX articles_article_number_idx ON articles (article_number);
CREATE INDEX articles_content_hash_idx  ON articles (content_hash);
