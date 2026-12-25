# SreemanOS — API Contract

> Status: **Draft for approval** · Phase 1 · Last updated 2026-12-17
> This file is the single agreement between `frontend/` and `backend/`. Change it first, then both sides.

## 1. Conventions

| Topic | Rule |
|---|---|
| Base path | Browser: `https://{site}/api/...` (proxied). Backend: `https://{backend}/api/...` |
| Format | JSON, UTF-8, `camelCase` keys. Absent optional values are `null` (never omitted) |
| Dates | Date-time: ISO-8601 UTC (`2026-12-17T09:30:00Z`). Date-only: `YYYY-MM-DD` |
| IDs | Numbers (`long`). Public URLs use `slug` |
| Success bodies | The resource itself (no wrapper). Lists that can grow use `PageResponse` |
| Create | `201 Created` + `Location` header + body |
| Delete | `204 No Content` |
| Errors | RFC 9457 `application/problem+json` (see §2) |
| Auth | `SESSION` cookie (HttpOnly). State-changing admin requests send `X-XSRF-TOKEN` header = value of `XSRF-TOKEN` cookie |
| Pagination | `?page=0&size=20&sort=field,asc`; `size` max 100 |
| Markdown | Fields ending in `Markdown` contain raw Markdown; the frontend renders and sanitises |

### 1.1 `PageResponse<T>`

```json
{ "items": [], "page": 0, "size": 20, "totalItems": 42, "totalPages": 3 }
```

### 1.2 `Media` (embedded wherever a file is referenced)

```json
{
  "id": 17,
  "url": "https://res.cloudinary.com/<cloud>/image/upload/v1/sreemanos/project/abc.webp",
  "resourceType": "IMAGE",
  "mimeType": "image/webp",
  "width": 1600,
  "height": 900,
  "altText": "Lumora product listing page"
}
```

### 1.3 Shared enums

| Enum | Values |
|---|---|
| `ContentStatus` | `DRAFT`, `PUBLISHED`, `ARCHIVED` |
| `ProjectCategory` | `FULL_STACK`, `BACKEND`, `FRONTEND`, `MOBILE`, `AUTOMATION_TESTING`, `DATA`, `OTHER` |
| `SkillCategory` | `LANGUAGE`, `FRONTEND`, `BACKEND`, `DATABASE`, `DEVOPS_CLOUD`, `TESTING`, `TOOLS`, `CORE_CS`, `OTHER` |
| `Proficiency` | `FAMILIAR`, `PROFICIENT`, `ADVANCED` (or `null`) |
| `AchievementType` | `CERTIFICATION`, `AWARD`, `HACKATHON`, `COMPETITION`, `ACADEMIC`, `OTHER` |
| `EmploymentType` | `INTERNSHIP`, `FULL_TIME`, `PART_TIME`, `CONTRACT`, `FREELANCE` |
| `WorkMode` | `ONSITE`, `REMOTE`, `HYBRID` |
| `MediaPurpose` | `PROFILE`, `PROJECT`, `SKILL`, `CERTIFICATE`, `LOGO`, `RESUME`, `BLOG`, `OTHER` |
| `SocialPlatform` | `GITHUB`, `LINKEDIN`, `LEETCODE`, `HACKERRANK`, `X`, `EMAIL`, `WEBSITE`, `OTHER` |
| `MessageState` | `UNREAD`, `READ`, `ARCHIVED` |
| `RepoReviewState` | `NEW`, `IMPORTED`, `IGNORED` |

## 2. Errors

```json
{
  "type": "https://sreemanos.dev/problems/validation",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "instance": "/api/admin/projects",
  "errors": [
    { "field": "slug", "message": "must contain only lowercase letters, numbers and hyphens" }
  ]
}
```

`field` is the JSON path of the bad value (`socialLinks[0].url`, `images[2].mediaId`). A wrong type or unknown enum value in otherwise valid JSON is reported the same way. Rules that compare two fields use a pseudo-field: `dateRangeValid` (end before start) or `yearRangeValid` (education years). Only syntactically broken JSON gives `malformed-request`.

| Status | When | `type` suffix |
|---|---|---|
| 400 | Validation / malformed JSON | `validation`, `malformed-request` |
| 401 | Not logged in / bad credentials | `unauthenticated`, `invalid-credentials` |
| 403 | Missing/invalid CSRF token | `forbidden` |
| 404 | Not found, or not published (public) | `not-found` |
| 409 | Slug taken, slug change on a published project without `confirmSlugChange`, duplicate skill name in a category, sync already running, deleting the active resume | `conflict` |
| 413 | Upload too large | `payload-too-large` |
| 415 | Unsupported file type | `unsupported-media-type` |
| 429 | Rate limit (login, contact) — includes `Retry-After` header | `rate-limited` |
| 500 | Unexpected | `internal` (no stack traces) |

## 3. Authentication — `/api/auth`

| Method | Path | Auth | Request | Response |
|---|---|---|---|---|
| GET | `/api/auth/csrf` | none | — | `204`, sets `XSRF-TOKEN` cookie |
| POST | `/api/auth/login` | none + CSRF | `LoginRequest` | `200 AdminMe`, sets `SESSION` |
| POST | `/api/auth/logout` | admin + CSRF | — | `204`, clears session |
| GET | `/api/auth/me` | admin | — | `200 AdminMe` / `401` |
| PUT | `/api/auth/password` | admin + CSRF | `ChangePasswordRequest` | `204`, other sessions invalidated |

```json
// LoginRequest
{ "email": "admin@example.com", "password": "••••••••" }
// AdminMe
{ "id": 1, "email": "admin@example.com", "displayName": "Sreeman", "role": "ADMIN", "lastLoginAt": "2026-12-17T09:30:00Z" }
// ChangePasswordRequest — newPassword: 12–128 chars
{ "currentPassword": "…", "newPassword": "…" }
```

## 4. Public API — `/api/public` (read-only, published content only, cacheable)

| Method | Path | Response |
|---|---|---|
| GET | `/api/public/profile` | `PublicProfile` / `404` until the admin saves the profile for the first time |
| GET | `/api/public/projects?category=&technology=` | `ProjectSummary[]` (featured first, then `displayOrder`) |
| GET | `/api/public/projects/slugs` | `string[]` (for `generateStaticParams`, sitemap) |
| GET | `/api/public/projects/{slug}` | `ProjectDetail` / `404` |
| GET | `/api/public/technologies` | `Technology[]` used by published projects (filter chips) |
| GET | `/api/public/skills` | `SkillGroup[]` (visible only, grouped by category) |
| GET | `/api/public/experience` | `Experience[]` (current first, then `startDate` desc) |
| GET | `/api/public/achievements?type=` | `Achievement[]` (`issuedOn` desc) |
| GET | `/api/public/education` | `Education[]` |
| GET | `/api/public/resume` | `PublicResume` / `404` if none active |
| POST | `/api/public/contact` | `ContactRequest` → `202 Accepted` (no CSRF; rate limited 3/hour/IP) |
| GET | `/api/public/blog?page=&size=&tag=` | `PageResponse<BlogPostSummary>` (V2) |
| GET | `/api/public/blog/{slug}` | `BlogPostDetail` (V2) |

```json
// PublicProfile
{
  "fullName": "Sreeman Narasimha",
  "headline": "…",
  "shortBio": "…",
  "aboutMarkdown": "…",
  "location": "…",
  "publicEmail": "…",
  "photo": { /* Media */ },
  "socialLinks": [ { "platform": "GITHUB", "url": "https://github.com/…", "label": "GitHub" } ],
  "openToWork": true,
  "seoTitle": "…",
  "seoDescription": "…",
  "resumeAvailable": true
}

// Technology
{ "id": 3, "name": "Spring Boot", "slug": "spring-boot" }

// ProjectSummary
{
  "id": 1,
  "title": "Lumora",
  "slug": "lumora",
  "summary": "…",
  "category": "FULL_STACK",
  "thumbnail": { /* Media */ },
  "technologies": [ { "id": 3, "name": "Spring Boot", "slug": "spring-boot" } ],
  "githubUrl": "https://github.com/…/lumora",
  "liveUrl": null,
  "featured": true
}

// ProjectDetail = ProjectSummary +
{
  "bodyMarkdown": "…",
  "role": "…",
  "startedOn": "2026-01-10",
  "completedOn": "2026-03-02",
  "images": [ { "id": 9, "caption": "…", "media": { /* Media */ } } ],
  "github": {                                   // null when not linked (V2)
    "stars": 5, "forks": 2, "primaryLanguage": "Java",
    "languages": { "Java": 81234, "JavaScript": 20311 },
    "topics": ["spring-boot", "react"], "pushedAt": "2026-12-01T10:00:00Z"
  },
  "seoTitle": "…",
  "seoDescription": "…",
  "publishedAt": "2026-03-05T08:00:00Z",
  "updatedAt": "2026-12-10T08:00:00Z"
}

// SkillGroup
{ "category": "BACKEND", "skills": [ { "id": 4, "name": "Spring Boot", "proficiency": "PROFICIENT", "icon": null, "iconKey": "spring" } ] }

// Experience
{
  "id": 1, "company": "KodNest Technologies", "roleTitle": "Software Development Intern",
  "employmentType": "INTERNSHIP", "location": "…", "workMode": "ONSITE",
  "startDate": "…", "endDate": null, "current": true,
  "descriptionMarkdown": "- …", "companyUrl": null, "logo": null,
  "technologies": [ /* Technology */ ]
}

// Achievement
{
  "id": 1, "title": "…", "type": "CERTIFICATION", "issuer": "…", "issuedOn": "2026-05-01",
  "expiresOn": null, "credentialId": null, "credentialUrl": null, "description": null,
  "certificate": { /* Media */ }
}

// Education
{
  "id": 1, "institution": "Audisankara Institute of Technology", "degree": "B.Tech",
  "fieldOfStudy": "Electronics and Communication Engineering", "startYear": 2022, "endYear": 2026,
  "grade": null, "description": null, "location": null, "logo": null
}

// PublicResume
{ "label": "…", "url": "https://res.cloudinary.com/…/resume.pdf", "updatedAt": "2026-12-01T00:00:00Z" }

// ContactRequest — "website" is a honeypot and must be empty
{ "name": "…", "email": "…", "subject": "…", "message": "…", "website": "" }
```

`ContactRequest` rules: `name` 2–100 characters, one line; `email` valid, ≤ 254; `subject` optional, ≤ 150, one line; `message` 10–5000; `website` ≤ 500. Every attempt counts toward the 3-per-hour limit, including invalid ones. A filled honeypot also gets `202`, but nothing is stored or emailed. The message is stored first; the email notification is sent after commit, and its failure does not change the response.

Values in examples are placeholders, not confirmed facts (see open questions in `PROJECT_REQUIREMENTS.md`).

## 5. Admin API — `/api/admin` (ADMIN session; CSRF on writes)

### 5.1 Dashboard

| Method | Path | Response |
|---|---|---|
| GET | `/api/admin/dashboard` | `DashboardSummary` |
| GET | `/api/admin/activity?page=&size=` | `PageResponse<Activity>` |

```json
// DashboardSummary
{
  "projects": { "total": 12, "published": 9, "draft": 3, "archived": 0 },
  "achievements": 8, "skills": 24, "unreadMessages": 2,
  "reposAwaitingReview": 3,
  "lastSync": { "status": "SUCCESS", "finishedAt": "…", "reposAdded": 1 },
  "recentActivity": [ { "id": 51, "action": "PUBLISHED", "entityType": "PROJECT", "entityId": 1, "summary": "Lumora published", "createdAt": "…" } ]
}
```

### 5.2 Projects

| Method | Path | Request | Response |
|---|---|---|---|
| GET | `/api/admin/projects?status=&q=&page=&size=&sort=` | — | `PageResponse<AdminProjectSummary>` |
| GET | `/api/admin/projects/{id}` | — | `AdminProject` |
| POST | `/api/admin/projects` | `ProjectRequest` | `201 AdminProject` (always `DRAFT`) |
| PUT | `/api/admin/projects/{id}` | `ProjectRequest` | `200 AdminProject` |
| DELETE | `/api/admin/projects/{id}` | — | `204` |
| PATCH | `/api/admin/projects/{id}/publish` | — | `200 AdminProject` (summary and category are required on save, so publishing cannot fail on them) |
| PATCH | `/api/admin/projects/{id}/unpublish` | — | `200` → `DRAFT` |
| PATCH | `/api/admin/projects/{id}/archive` | — | `200` → `ARCHIVED` |
| PATCH | `/api/admin/projects/{id}/featured` | `{ "featured": true }` | `200` |
| PUT | `/api/admin/projects/order` | `{ "ids": [3,1,2] }` | `204` |
| PUT | `/api/admin/projects/{id}/images` | `{ "images": [ { "mediaId": 9, "caption": "…" } ] }` (full ordered list) | `200 AdminProject` |
| GET | `/api/admin/projects/slug-available?slug=&excludeId=` | — | `{ "available": true }` |

```json
// ProjectRequest
{
  "title": "Lumora",                 // required, 1–200
  "slug": "lumora",                  // optional on create (generated from title); kebab-case, ≤220
  "summary": "…",                    // required, ≤300
  "bodyMarkdown": "…",               // optional, ≤50 000
  "category": "FULL_STACK",          // required
  "role": "…",
  "githubUrl": "https://github.com/…",   // http(s) URL or null
  "liveUrl": null,
  "thumbnailMediaId": 17,
  "technologies": ["Java", "Spring Boot", "React"],   // names; unknown names are created in the catalogue
  "startedOn": null, "completedOn": null,
  "seoTitle": null, "seoDescription": null,
  "confirmSlugChange": false         // must be true to change the slug of a PUBLISHED project
}
// AdminProject = ProjectDetail + { "status": "DRAFT", "displayOrder": 0, "githubRepositoryId": null, "createdAt": "…" }
// AdminProjectSummary = { id, title, slug, category, status, featured, thumbnail, updatedAt }
```

### 5.3 Skills

| Method | Path | Request | Response |
|---|---|---|---|
| GET | `/api/admin/skills` | — | `AdminSkill[]` |
| POST | `/api/admin/skills` | `SkillRequest` | `201 AdminSkill` |
| PUT | `/api/admin/skills/{id}` | `SkillRequest` | `200 AdminSkill` |
| DELETE | `/api/admin/skills/{id}` | — | `204` |
| PUT | `/api/admin/skills/order` | `{ "ids": [...] }` | `204` |

```json
// SkillRequest
{ "name": "Spring Boot", "category": "BACKEND", "proficiency": "PROFICIENT", "iconMediaId": null, "iconKey": "spring", "visible": true }
```

### 5.4 Achievements, Experience, Education

Same pattern for each `{resource}` in `achievements`, `experience`, `education`:

| Method | Path | Response |
|---|---|---|
| GET | `/api/admin/{resource}?status=` | `Admin{Resource}[]` |
| GET | `/api/admin/{resource}/{id}` | `Admin{Resource}` |
| POST | `/api/admin/{resource}` | `201` (`DRAFT`) |
| PUT | `/api/admin/{resource}/{id}` | `200` |
| DELETE | `/api/admin/{resource}/{id}` | `204` |
| PATCH | `/api/admin/{resource}/{id}/publish` · `/unpublish` · `/archive` | `200` |
| PUT | `/api/admin/{resource}/order` | `204` |

```json
// AchievementRequest
{ "title": "…", "type": "CERTIFICATION", "issuer": "…", "issuedOn": "2026-05-01", "expiresOn": null,
  "credentialId": null, "credentialUrl": null, "description": null, "certificateMediaId": 21 }
// ExperienceRequest
{ "company": "…", "roleTitle": "…", "employmentType": "INTERNSHIP", "location": null, "workMode": null,
  "startDate": "2026-01-01", "endDate": null, "descriptionMarkdown": "- …", "companyUrl": null,
  "logoMediaId": null, "technologies": ["Java"] }
// EducationRequest
{ "institution": "…", "degree": "B.Tech", "fieldOfStudy": "…", "startYear": 2022, "endYear": 2026,
  "grade": null, "description": null, "location": null, "logoMediaId": null }
```

Admin response objects = public object + `status`, `publishedAt`, `displayOrder`, `createdAt`, `updatedAt`.

### 5.5 Profile

| Method | Path | Request | Response |
|---|---|---|---|
| GET | `/api/admin/profile` | — | `PublicProfile` + `updatedAt` |
| PUT | `/api/admin/profile` | `ProfileRequest` | `200` |

```json
// ProfileRequest
{ "fullName": "…", "headline": "…", "shortBio": "…", "aboutMarkdown": "…", "location": "…",
  "publicEmail": "…", "photoMediaId": 3, "socialLinks": [ { "platform": "GITHUB", "url": "…", "label": "GitHub" } ],
  "openToWork": true, "seoTitle": "…", "seoDescription": "…" }
```

### 5.6 Media

| Method | Path | Request | Response |
|---|---|---|---|
| POST | `/api/admin/media` | `multipart/form-data`: `file`, `purpose`, `altText` (required for images) | `201 Media` |
| GET | `/api/admin/media?purpose=&page=&size=` | — | `PageResponse<Media>` |
| PATCH | `/api/admin/media/{id}` | `{ "altText": "…" }` | `200 Media` |
| DELETE | `/api/admin/media/{id}` | — | `204` (409 if referenced by an active resume) |

Limits: images (JPEG/PNG/WebP) ≤ 5 MB; PDF ≤ 10 MB (purposes `RESUME`, `CERTIFICATE` only).

### 5.7 Resumes

| Method | Path | Request | Response |
|---|---|---|---|
| GET | `/api/admin/resumes` | — | `AdminResume[]` (newest first) |
| POST | `/api/admin/resumes` | `multipart`: `file` (PDF), `label`, `activate` (bool, default true) | `201 AdminResume` |
| PATCH | `/api/admin/resumes/{id}/activate` | — | `200` (previous active is deactivated in the same transaction) |
| DELETE | `/api/admin/resumes/{id}` | — | `204` (409 if active) |

```json
// AdminResume
{ "id": 4, "label": "…", "active": true, "file": { /* Media */ }, "createdAt": "…" }
```

### 5.8 Contact messages

| Method | Path | Request | Response |
|---|---|---|---|
| GET | `/api/admin/messages?state=&page=&size=` | — | `PageResponse<ContactMessage>` |
| GET | `/api/admin/messages/{id}` | — | `ContactMessage` |
| PATCH | `/api/admin/messages/{id}` | `{ "state": "READ" }` (`UNREAD`, `READ`, `ARCHIVED`) | `ContactMessage` |
| DELETE | `/api/admin/messages/{id}` | — | `204` |

Newest first. `state` filter is optional. Messages never trigger revalidation (they are not public).

```json
// ContactMessage — "notified" is true once the notification email was accepted by the SMTP server
{
  "id": 7, "name": "…", "email": "…", "subject": "…", "message": "…",
  "state": "UNREAD", "notified": false, "createdAt": "2026-12-17T07:30:00.123456Z"
}
```

### 5.9 GitHub (V2)

| Method | Path | Request | Response |
|---|---|---|---|
| GET | `/api/admin/github/repositories?reviewState=&includeForks=false&page=&size=` | — | `PageResponse<GithubRepository>` |
| GET | `/api/admin/github/repositories/{id}` | — | `GithubRepository` |
| GET | `/api/admin/github/repositories/{id}/readme` | — | `{ "markdown": "…" }` (fetched live, not stored) |
| PATCH | `/api/admin/github/repositories/{id}` | `{ "reviewState": "IGNORED" }` or `"NEW"` | `200` |
| POST | `/api/admin/github/sync` | — | `202 { "syncLogId": 12 }` / `409` if running |
| GET | `/api/admin/github/sync-logs?page=&size=` | — | `PageResponse<SyncLog>` |
| POST | `/api/admin/github/import/{id}` | — | `201 AdminProject` (`DRAFT`), repo → `IMPORTED`; `409` if already imported |

```json
// GithubRepository
{
  "id": 5, "githubId": 123456789, "name": "lumora", "fullName": "user/lumora",
  "description": "…", "htmlUrl": "https://github.com/user/lumora", "homepageUrl": null,
  "primaryLanguage": "Java", "languages": { "Java": 81234 }, "topics": ["spring-boot"],
  "stars": 5, "forks": 2, "isFork": false, "isArchived": false,
  "repoPushedAt": "…", "reviewState": "NEW", "linkedProjectId": null,
  "firstSeenAt": "…", "lastSyncedAt": "…", "removedAt": null
}
// SyncLog
{ "id": 12, "triggerType": "MANUAL", "status": "SUCCESS", "startedAt": "…", "finishedAt": "…",
  "reposSeen": 18, "reposAdded": 1, "reposUpdated": 4, "reposRemoved": 0, "apiCalls": 6,
  "rateLimitRemaining": 4990, "errorMessage": null }
```

### 5.10 Blog (V2)

`/api/admin/blog` follows the §5.4 pattern with `BlogPostRequest { title, slug, excerpt, bodyMarkdown, coverMediaId, tags[], seoTitle, seoDescription }`; `readingMinutes` is computed by the server.

## 6. Webhooks and internal hooks

| Method | Path | Caller | Auth |
|---|---|---|---|
| POST | `/api/webhooks/github` (backend, V2) | GitHub | `X-Hub-Signature-256` HMAC |
| POST | `/internal/revalidate` (frontend) | Backend | `Authorization: Bearer {REVALIDATE_SECRET}`; body `{ "tags": ["projects", "project:lumora"] }` → `200 { "revalidated": true }` |

Tags sent per change:

| Change | Tags |
|---|---|
| Project publish/unpublish/archive/update/delete (if it was or becomes published) | `projects`, `project:{slug}` (old and new slug on rename), `technologies` |
| Skill change | `skills` |
| Experience / achievement / education change | `experience` / `achievements` / `education` |
| Profile change | `profile` |
| Resume activate | `resume`, `profile` |
| Blog post change | `blog`, `post:{slug}` |
| GitHub sync (linked repos changed) | `project:{slug}` for each linked published project |
