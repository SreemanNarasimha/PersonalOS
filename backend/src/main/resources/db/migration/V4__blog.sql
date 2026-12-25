CREATE TABLE blog_posts (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title             VARCHAR(200) NOT NULL,
    slug              VARCHAR(220) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    excerpt           VARCHAR(300) NOT NULL,
    body_markdown     TEXT NOT NULL,
    cover_media_id    BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    tags              JSONB NOT NULL DEFAULT '[]'::jsonb,
    reading_minutes   INT      NOT NULL DEFAULT 1,
    status            VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at      TIMESTAMPTZ,
    display_order     INT NOT NULL DEFAULT 0,
    seo_title         VARCHAR(70),
    seo_description   VARCHAR(160),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)
);
CREATE INDEX ix_blog_posts_public ON blog_posts (status, published_at DESC);