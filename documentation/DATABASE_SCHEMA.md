# SreemanOS — Database Schema

> Status: **Draft for approval** · Phase 1 · Last updated 2026-12-17
> Database: PostgreSQL 16+ · Migrations: Flyway (`backend/src/main/resources/db/migration`)

## 1. Conventions

- Table names: plural `snake_case`. Primary keys: `id BIGINT GENERATED ALWAYS AS IDENTITY`.
- Every table has `created_at` and `updated_at` (`TIMESTAMPTZ NOT NULL DEFAULT now()`); `updated_at` is maintained by JPA `@PreUpdate` (no DB trigger needed).
- Enumerations are `VARCHAR` + `CHECK` constraints (readable, easy to extend in a migration) mapped with `@Enumerated(EnumType.STRING)`.
- Visitor-facing content uses `status` (`DRAFT` | `PUBLISHED` | `ARCHIVED`) plus `published_at`.
- Ordering uses `display_order INT NOT NULL DEFAULT 0` (ascending).
- Long text is Markdown in `TEXT` columns.
- Foreign keys to media use `ON DELETE SET NULL` so a removed asset never breaks content.
- `spring_session` / `spring_session_attributes` come from Spring Session's own schema script, added as a Flyway migration (`V2__spring_session.sql`).

## 2. Entity-relationship diagram

```mermaid
erDiagram
    admin_users ||--o{ admin_activity : performs
    profile }o--o| media_assets : photo
    projects ||--o{ project_images : has
    project_images }o--|| media_assets : uses
    projects }o--o| media_assets : thumbnail
    projects ||--o{ project_technologies : uses
    technologies ||--o{ project_technologies : tagged
    projects }o--o| github_repositories : "linked to"
    experience ||--o{ experience_technologies : uses
    technologies ||--o{ experience_technologies : tagged
    skills }o--o| media_assets : icon
    achievements }o--o| media_assets : certificate
    experience }o--o| media_assets : logo
    education }o--o| media_assets : logo
    resumes }o--|| media_assets : file
    blog_posts }o--o| media_assets : cover

    projects {
      bigint id PK
      varchar title
      varchar slug UK
      varchar summary
      text body
      varchar category
      varchar status
      boolean featured
      bigint github_repository_id FK
    }
    github_repositories {
      bigint id PK
      bigint github_id UK
      varchar name
      varchar review_state
      timestamptz pushed_at
    }
```

(Diagram shows key columns only; full definitions below.)

## 3. Tables

| Table | Purpose | Release |
|---|---|---|
| `admin_users` | Admin credentials | V1 |
| `profile` | Single-row personal information and site settings | V1 |
| `media_assets` | Every uploaded file (Cloudinary reference) | V1 |
| `technologies` | Shared catalogue of technology names | V1 |
| `projects` | Projects | V1 |
| `project_technologies` | Project ↔ technology (ordered) | V1 |
| `project_images` | Project screenshots (ordered) | V1 |
| `skills` | Technical skills | V1 |
| `achievements` | Certifications, awards, hackathons | V1 |
| `experience` | Work experience | V1 |
| `education` | Academic history | V1 |
| `resumes` | Resume versions, one active | V1 |
| `contact_messages` | Visitor messages | V1 |
| `admin_activity` | Audit/recent-activity log | V1 |
| `github_repositories` | Synced repository metadata + review state | V2 (created in V1 migration set as `V3`) |
| `github_sync_logs` | Sync history | V2 |
| `blog_posts` | Articles | V2 |

## 4. Flyway `V1__core_schema.sql`

```sql
-- ===== Admin =====
CREATE TABLE admin_users (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email           VARCHAR(254) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,          -- BCrypt
    display_name    VARCHAR(100) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'ADMIN' CHECK (role IN ('ADMIN')),
    last_login_at   TIMESTAMPTZ,
    password_changed_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ===== Media =====
CREATE TABLE media_assets (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    provider             VARCHAR(20)  NOT NULL DEFAULT 'CLOUDINARY',
    public_id            VARCHAR(255) NOT NULL UNIQUE,
    url                  TEXT         NOT NULL,          -- secure https URL
    resource_type        VARCHAR(10)  NOT NULL CHECK (resource_type IN ('IMAGE','RAW')),
    mime_type            VARCHAR(100) NOT NULL,
    purpose              VARCHAR(30)  NOT NULL CHECK (purpose IN
                           ('PROFILE','PROJECT','SKILL','CERTIFICATE','LOGO','RESUME','BLOG','OTHER')),
    original_filename    VARCHAR(255),
    size_bytes           BIGINT       NOT NULL CHECK (size_bytes > 0),
    width                INT,
    height               INT,
    alt_text             VARCHAR(300),                   -- required by API for images
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ===== Profile (exactly one row, id = 1) =====
CREATE TABLE profile (
    id                 BIGINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    full_name          VARCHAR(120) NOT NULL,
    headline           VARCHAR(200) NOT NULL,
    short_bio          VARCHAR(500),
    about_markdown     TEXT,
    location           VARCHAR(120),
    public_email       VARCHAR(254),
    photo_media_id     BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    social_links       JSONB NOT NULL DEFAULT '[]'::jsonb,  -- [{ "platform": "GITHUB", "url": "...", "label": "..." }]
    seo_title          VARCHAR(70),
    seo_description    VARCHAR(160),
    open_to_work       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ===== Technologies =====
CREATE TABLE technologies (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL,
    slug        VARCHAR(70) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_technologies_name_ci ON technologies (lower(name));

-- ===== Projects =====
CREATE TABLE projects (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title                 VARCHAR(200) NOT NULL,
    slug                  VARCHAR(220) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    summary               VARCHAR(300) NOT NULL,          -- card text
    body_markdown         TEXT,                           -- detail page
    category              VARCHAR(30) NOT NULL CHECK (category IN
                            ('FULL_STACK','BACKEND','FRONTEND','MOBILE','AUTOMATION_TESTING','DATA','OTHER')),
    role                  VARCHAR(120),                   -- e.g. "Solo developer"
    github_url            TEXT,
    live_url              TEXT,
    thumbnail_media_id    BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    featured              BOOLEAN NOT NULL DEFAULT FALSE,
    display_order         INT     NOT NULL DEFAULT 0,
    status                VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at          TIMESTAMPTZ,
    started_on            DATE,
    completed_on          DATE,
    github_repository_id  BIGINT,                         -- FK added in V3 when github_repositories exists
    seo_title             VARCHAR(70),
    seo_description       VARCHAR(160),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (completed_on IS NULL OR started_on IS NULL OR completed_on >= started_on),
    CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)
);
CREATE INDEX ix_projects_public ON projects (status, featured DESC, display_order);

CREATE TABLE project_technologies (
    project_id     BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    technology_id  BIGINT NOT NULL REFERENCES technologies(id) ON DELETE RESTRICT,
    display_order  INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (project_id, technology_id)
);
CREATE INDEX ix_project_technologies_tech ON project_technologies (technology_id);

CREATE TABLE project_images (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id     BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    media_id       BIGINT NOT NULL REFERENCES media_assets(id) ON DELETE CASCADE,
    caption        VARCHAR(200),
    display_order  INT NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (project_id, media_id)
);

-- ===== Skills =====
CREATE TABLE skills (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name            VARCHAR(60) NOT NULL,
    category        VARCHAR(30) NOT NULL CHECK (category IN
                      ('LANGUAGE','FRONTEND','BACKEND','DATABASE','DEVOPS_CLOUD','TESTING','TOOLS','CORE_CS','OTHER')),
    proficiency     VARCHAR(12) CHECK (proficiency IN ('FAMILIAR','PROFICIENT','ADVANCED')),  -- nullable: hide levels
    icon_media_id   BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    icon_key        VARCHAR(60),         -- optional built-in icon name instead of upload
    visible         BOOLEAN NOT NULL DEFAULT TRUE,
    display_order   INT     NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (category, name)
);

-- ===== Achievements =====
CREATE TABLE achievements (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title                 VARCHAR(200) NOT NULL,
    type                  VARCHAR(20)  NOT NULL CHECK (type IN
                            ('CERTIFICATION','AWARD','HACKATHON','COMPETITION','ACADEMIC','OTHER')),
    issuer                VARCHAR(150) NOT NULL,
    issued_on             DATE NOT NULL,
    expires_on            DATE,
    credential_id         VARCHAR(120),
    credential_url        TEXT,
    description           VARCHAR(1000),
    certificate_media_id  BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    status                VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at          TIMESTAMPTZ,
    display_order         INT NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (expires_on IS NULL OR expires_on >= issued_on)
);
CREATE INDEX ix_achievements_public ON achievements (status, issued_on DESC);

-- ===== Experience =====
CREATE TABLE experience (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company             VARCHAR(150) NOT NULL,
    role_title          VARCHAR(150) NOT NULL,
    employment_type     VARCHAR(15) NOT NULL CHECK (employment_type IN
                          ('INTERNSHIP','FULL_TIME','PART_TIME','CONTRACT','FREELANCE')),
    location            VARCHAR(120),
    work_mode           VARCHAR(10) CHECK (work_mode IN ('ONSITE','REMOTE','HYBRID')),
    start_date          DATE NOT NULL,
    end_date            DATE,                          -- NULL = current
    description_markdown TEXT,                         -- bullet points
    company_url         TEXT,
    logo_media_id       BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    status              VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at        TIMESTAMPTZ,
    display_order       INT NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE TABLE experience_technologies (
    experience_id  BIGINT NOT NULL REFERENCES experience(id) ON DELETE CASCADE,
    technology_id  BIGINT NOT NULL REFERENCES technologies(id) ON DELETE RESTRICT,
    display_order  INT NOT NULL DEFAULT 0,
    PRIMARY KEY (experience_id, technology_id)
);

-- ===== Education =====
CREATE TABLE education (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    institution       VARCHAR(200) NOT NULL,
    degree            VARCHAR(150) NOT NULL,           -- e.g. "B.Tech"
    field_of_study    VARCHAR(150),                    -- e.g. "Electronics and Communication Engineering"
    start_year        SMALLINT NOT NULL,
    end_year          SMALLINT,                        -- expected or actual
    grade             VARCHAR(50),                     -- free text: "8.1 CGPA"
    description       VARCHAR(1000),
    location          VARCHAR(120),
    logo_media_id     BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    status            VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at      TIMESTAMPTZ,
    display_order     INT NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (end_year IS NULL OR end_year >= start_year)
);

-- ===== Resumes =====
CREATE TABLE resumes (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    label        VARCHAR(100) NOT NULL,                -- e.g. "Java Full Stack — Dec 2026"
    media_id     BIGINT NOT NULL REFERENCES media_assets(id) ON DELETE RESTRICT,
    active       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- At most one active resume
CREATE UNIQUE INDEX ux_resumes_single_active ON resumes (active) WHERE active;

-- ===== Contact messages =====
CREATE TABLE contact_messages (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL,
    subject       VARCHAR(150),
    message       VARCHAR(5000) NOT NULL,
    state         VARCHAR(10) NOT NULL DEFAULT 'UNREAD' CHECK (state IN ('UNREAD','READ','ARCHIVED')),
    ip_hash       VARCHAR(64),                          -- SHA-256 of IP + secret salt, for abuse control only
    user_agent    VARCHAR(300),
    notified      BOOLEAN NOT NULL DEFAULT FALSE,       -- email notification sent
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_contact_messages_state ON contact_messages (state, created_at DESC);

-- ===== Admin activity =====
CREATE TABLE admin_activity (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    admin_user_id  BIGINT REFERENCES admin_users(id) ON DELETE SET NULL,   -- NULL = system (e.g. sync)
    action         VARCHAR(30) NOT NULL,     -- CREATED, UPDATED, PUBLISHED, UNPUBLISHED, ARCHIVED, DELETED, UPLOADED, SYNCED, IMPORTED, LOGIN
    entity_type    VARCHAR(30) NOT NULL,     -- PROJECT, SKILL, ACHIEVEMENT, ...
    entity_id      BIGINT,
    summary        VARCHAR(300) NOT NULL,    -- "Lumora published"
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_admin_activity_recent ON admin_activity (created_at DESC);
```

## 5. Flyway `V2__spring_session.sql`

Copy of `org/springframework/session/jdbc/schema-postgresql.sql` from the pinned Spring Session version (do not hand-write it). Set `spring.session.jdbc.initialize-schema=never`.

## 6. Flyway `V3__github_integration.sql` (V2 feature, schema can ship early)

```sql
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
```

## 7. Flyway `V4__blog.sql` (V2)

```sql
CREATE TABLE blog_posts (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title             VARCHAR(200) NOT NULL,
    slug              VARCHAR(220) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    excerpt           VARCHAR(300) NOT NULL,
    body_markdown     TEXT NOT NULL,
    cover_media_id    BIGINT REFERENCES media_assets(id) ON DELETE SET NULL,
    tags              JSONB NOT NULL DEFAULT '[]'::jsonb,
    reading_minutes   SMALLINT NOT NULL DEFAULT 1,
    status            VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    published_at      TIMESTAMPTZ,
    seo_title         VARCHAR(70),
    seo_description   VARCHAR(160),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)
);
CREATE INDEX ix_blog_posts_public ON blog_posts (status, published_at DESC);
```

## 8. Seed data policy

- No personal content is seeded by migrations. Profile, projects, experience etc. are entered through the dashboard (or a one-off `R__dev_seed.sql` used **only** in the `dev` profile, filled with the owner's confirmed information).
- The admin user is created by `AdminBootstrap`, not by SQL.

## 9. Key queries and the indexes that serve them

| Query | Index |
|---|---|
| Published projects, featured first, ordered | `ix_projects_public` |
| Project by slug | `projects.slug` unique |
| Projects filtered by technology | `ix_project_technologies_tech` |
| Published achievements newest first | `ix_achievements_public` |
| Active resume | `ux_resumes_single_active` |
| Unread messages | `ix_contact_messages_state` |
| Recent activity (dashboard) | `ix_admin_activity_recent` |
| Repos awaiting review | `ix_github_repositories_review` |
