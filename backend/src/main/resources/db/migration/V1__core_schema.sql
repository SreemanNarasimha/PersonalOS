-- SreemanOS core schema. Source of truth: documentation/DATABASE_SCHEMA.md section 4.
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
    label        VARCHAR(100) NOT NULL,                -- e.g. "Java Full Stack - Dec 2026"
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
