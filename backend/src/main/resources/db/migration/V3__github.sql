-- GitHub integration (V2 features); see DATABASE_SCHEMA.md
CREATE TABLE github_repositories (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    github_id         BIGINT       NOT NULL UNIQUE,     -- stable across renames
    owner_login       VARCHAR(100) NOT NULL,
    name              VARCHAR(100) NOT NULL,
    full_name         VARCHAR(200) NOT NULL,
    description       VARCHAR(1000),
    html_url          TEXT NOT NULL,
    homepage_url      TEXT,
    primary_language  VARCHAR(60),
    languages         JSONB NOT NULL DEFAULT '{}'::jsonb,   -- {"Java": 81234, "TypeScript": 1200} (bytes)
    topics            JSONB NOT NULL DEFAULT '[]'::jsonb,   -- ["spring-boot","react"]
    stars             INT NOT NULL DEFAULT 0,
    forks             INT NOT NULL DEFAULT 0,
    is_fork           BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived       BOOLEAN NOT NULL DEFAULT FALSE,
    default_branch    VARCHAR(100),
    repo_created_at   TIMESTAMPTZ,
    repo_updated_at   TIMESTAMPTZ,
    repo_pushed_at    TIMESTAMPTZ,
    review_state      VARCHAR(10) NOT NULL DEFAULT 'NEW' CHECK (review_state IN ('NEW','IMPORTED','IGNORED')),
    first_seen_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_synced_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    removed_at        TIMESTAMPTZ,                       -- no longer returned by GitHub
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_github_repositories_review ON github_repositories (review_state, repo_pushed_at DESC);

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_github_repository
    FOREIGN KEY (github_repository_id) REFERENCES github_repositories(id) ON DELETE SET NULL;
CREATE UNIQUE INDEX ux_projects_github_repository ON projects (github_repository_id) WHERE github_repository_id IS NOT NULL;

CREATE TABLE github_sync_logs (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    trigger_type     VARCHAR(10) NOT NULL CHECK (trigger_type IN ('SCHEDULED','MANUAL','WEBHOOK')),
    status           VARCHAR(10) NOT NULL CHECK (status IN ('RUNNING','SUCCESS','NOT_MODIFIED','FAILED')),
    started_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    finished_at      TIMESTAMPTZ,
    repos_seen       INT NOT NULL DEFAULT 0,
    repos_added      INT NOT NULL DEFAULT 0,
    repos_updated    INT NOT NULL DEFAULT 0,
    repos_removed    INT NOT NULL DEFAULT 0,
    api_calls        INT NOT NULL DEFAULT 0,
    rate_limit_remaining INT,
    error_message    VARCHAR(2000),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_github_sync_logs_recent ON github_sync_logs (started_at DESC);

-- Stores the list ETag between runs
CREATE TABLE integration_state (
    key         VARCHAR(100) PRIMARY KEY,                -- e.g. 'github.repos.etag'
    value       TEXT,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
