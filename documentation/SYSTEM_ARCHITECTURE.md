# SreemanOS — System Architecture

> Status: **Draft for approval** · Phase 1 · Last updated 2026-12-17
> Read with: `PROJECT_REQUIREMENTS.md`, `DATABASE_SCHEMA.md`, `API_CONTRACT.md`, `UI_DESIGN.md`

## 1. Overview

```mermaid
flowchart TB
    V[Visitor browser] -->|HTTPS| CDN[Vercel CDN]
    A[Admin browser] -->|HTTPS| CDN
    CDN --> NX[Next.js app<br/>public + admin routes]
    NX -->|"/api/* rewrite (proxy)"| API[Spring Boot API<br/>Railway]
    NX -->|server-side fetch at build/revalidate| API
    API -->|on-demand revalidate| NX
    API --> DB[(PostgreSQL)]
    API --> CL[Cloudinary]
    API --> GH[GitHub REST API]
    API --> MAIL[SMTP / email provider]
    GH -.webhooks V2.-> API
```

Four layers:

| Layer | Technology | Responsibility |
|---|---|---|
| Frontend | Next.js (App Router), TypeScript, Tailwind, shadcn/ui, Framer Motion, TanStack Query, React Hook Form, Zod | Render public pages (static + revalidated); admin SPA-style screens |
| Backend | Java 21, Spring Boot 4.x, Spring Security, Spring Session JDBC, Spring Data JPA/Hibernate, Flyway, Maven | Business logic, auth, validation, integrations, scheduling |
| Database | PostgreSQL 16+ | All content, sessions, sync history, activity log |
| Integrations | GitHub REST API, Cloudinary, email provider, Vercel Analytics | External data, file storage, notifications, traffic |

Pin exact versions when the projects are generated in Phases 2–3 and record them in `DEVELOPMENT_PROGRESS.md`.

## 2. Frontend architecture

### 2.1 Repository layout

```text
frontend/
├── public/                     # favicon, og-default.png, static assets
├── src/
│   ├── app/
│   │   ├── (public)/
│   │   │   ├── layout.tsx      # site header/footer
│   │   │   ├── page.tsx        # home
│   │   │   ├── about/page.tsx
│   │   │   ├── projects/page.tsx
│   │   │   ├── projects/[slug]/page.tsx
│   │   │   ├── skills/page.tsx
│   │   │   ├── experience/page.tsx
│   │   │   ├── achievements/page.tsx
│   │   │   ├── education/page.tsx
│   │   │   ├── blog/…          # V2
│   │   │   └── contact/page.tsx
│   │   ├── admin/
│   │   │   ├── login/page.tsx
│   │   │   └── (dashboard)/
│   │   │       ├── layout.tsx  # sidebar shell, session guard
│   │   │       ├── page.tsx    # overview  → /admin
│   │   │       ├── projects/…  # list, new, [id]
│   │   │       ├── github/…    # V2
│   │   │       ├── skills/ achievements/ experience/ education/
│   │   │       ├── resume/ messages/ blog/ settings/
│   │   ├── internal/revalidate/route.ts   # on-demand revalidation hook
│   │   ├── sitemap.ts
│   │   ├── robots.ts
│   │   └── not-found.tsx
│   ├── components/{public,admin,shared,ui}/
│   ├── services/               # one file per backend module, typed fetchers
│   ├── hooks/                  # TanStack Query hooks for admin
│   ├── types/                  # API DTO types — mirror API_CONTRACT.md
│   ├── lib/                    # api client, markdown renderer, utils
│   └── proxy.ts                # (Next.js 16 name for middleware) redirects /admin/* to /admin/login if no session cookie
├── next.config.ts              # rewrites /api/:path* → BACKEND_URL
└── package.json
```

Admin URLs: `/admin` (overview), `/admin/projects`, `/admin/projects/new`, `/admin/projects/{id}` … The `(dashboard)` route group gives them a shared shell without adding `/dashboard` to every URL.

### 2.2 Rendering strategy

| Route | Strategy | Data source |
|---|---|---|
| Public pages | Static generation, `fetch(..., { next: { tags: [...] } })`, fallback `revalidate: 3600` | Server-side fetch to `BACKEND_INTERNAL_URL/api/public/*` |
| `/projects/[slug]` | `generateStaticParams` from published slugs; unknown slugs rendered on demand then cached; `notFound()` on 404 | Same |
| Contact form | Static page + client component posting to `/api/public/contact` | Browser → rewrite → backend |
| Admin pages | Client components, TanStack Query; the static shell renders a spinner inside `<Suspense>` and all data loads in the browser (no `dynamic` export under Cache Components). API client: `src/lib/admin/api.ts` | Browser → `/api/admin/*` via rewrite, cookie sent automatically |

Cache tags: `profile`, `projects`, `project:{slug}`, `skills`, `experience`, `achievements`, `education`, `resume`, `blog`, `post:{slug}`.

### 2.3 Data access rules

- Never hardcode portfolio content in components. All content comes from the API (Phase 2's mock data was removed in Phase 4; `scripts/seed-local.mjs` loads sample content into a local backend). Before the profile is first saved, `GET /api/public/profile` returns 404 and the site renders with `NEXT_PUBLIC_SITE_NAME` and empty sections.
- Next.js 16 Cache Components are on: public reads are `'use cache'` functions with `cacheLife('hours')` and `cacheTag(...)` (see `src/services/portfolio.ts`); `/internal/revalidate` calls `revalidateTag(tag, 'max')` (stale-while-revalidate: a backend outage never takes a page down, the last good version keeps being served) and then, with `after()`, requests the affected pages itself so they regenerate before real visitors arrive. `{ expire: 0 }` was tried and rejected: it made `/projects` return 500 when the backend was down right after a change.
- `src/types` mirrors `API_CONTRACT.md`. Any contract change updates both the doc and the types in the same commit.
- One shared `apiClient` handles base URL, JSON, the CSRF header (`X-XSRF-TOKEN` from the `XSRF-TOKEN` cookie), and maps Problem Details into a typed `ApiError`.
- Admin forms: React Hook Form + Zod schemas that mirror backend validation (lengths, required fields, URL formats).

## 3. Backend architecture

### 3.1 Package layout (modular monolith)

```text
backend/src/main/java/com/sreeman/portfolio/
├── PortfolioApplication.java
├── config/          # SecurityConfig, CorsConfig, WebConfig, JacksonConfig, SchedulingConfig, AppProperties
├── security/        # AdminUserDetailsService, LoginController, LoginRateLimiter, AdminBootstrap
├── common/
│   ├── entity/      # BaseEntity (id, createdAt, updatedAt), ContentStatus enum
│   ├── exception/   # NotFoundException, ConflictException, GlobalExceptionHandler (ProblemDetail)
│   ├── response/    # PageResponse<T>
│   ├── revalidation/# RevalidationClient + ContentChangedEvent listener (after-commit)
│   ├── activity/    # ActivityLogService
│   └── util/        # SlugGenerator, MarkdownSanitizer (if needed)
└── modules/
    ├── profile/  projects/  skills/  achievements/  experience/  education/
    ├── resume/   media/     contact/ dashboard/     blog/ (V2)   github/ (V2)
```

Each module:

```text
projects/
├── controller/   PublicProjectController, AdminProjectController
├── service/      ProjectService
├── repository/   ProjectRepository
├── entity/       Project, ProjectImage
├── dto/          ProjectRequest, ProjectSummaryResponse, ProjectDetailResponse, …
└── mapper/       ProjectMapper (MapStruct or hand-written)
```

Rules:

- Controllers are thin: validate, call one service method, return a DTO. Entities never leave the service layer.
- Public and admin controllers are separate classes so security rules map cleanly to URL prefixes.
- Modules talk to each other only through service interfaces (e.g. `ProjectService` uses `MediaService`, never `MediaRepository`).
- Publish-affecting changes publish a `ContentChangedEvent(tags)`; a `@TransactionalEventListener(phase = AFTER_COMMIT)` calls the frontend revalidation hook asynchronously, with retries. A failed revalidation is logged, never rolls back the change (the 1 h fallback covers it).
- `spring.jpa.hibernate.ddl-auto=validate`; `spring.jpa.open-in-view=false`.

### 3.2 Cross-cutting concerns

| Concern | Approach |
|---|---|
| Validation | Jakarta Bean Validation on request DTOs; custom `@Slug`, `@HttpUrl` validators |
| Errors | `@RestControllerAdvice` → `ProblemDetail` with `type`, `title`, `status`, `detail`, `errors[]` for field errors |
| Pagination | `Pageable` in, `PageResponse<T>` out; max page size 100 |
| Time | All timestamps `TIMESTAMPTZ`, serialised ISO-8601 UTC; date-only fields as `LocalDate` |
| Logging | SLF4J, JSON logs in prod, request id in MDC; never log passwords, tokens or message bodies |
| Testing | Unit tests for services; `@WebMvcTest` for controllers + security; `@SpringBootTest` + MockMvc against a real embedded PostgreSQL 17 (zonky `embedded-postgres`; Testcontainers needs Docker, which the dev machine does not have) for the full stack: Flyway, schema validation, security, sessions |

## 4. Authentication and authorisation

```mermaid
sequenceDiagram
    participant B as Admin browser
    participant N as Next.js (Vercel)
    participant S as Spring Boot
    participant D as PostgreSQL
    B->>N: GET /api/auth/csrf
    N->>S: proxy
    S-->>B: Set-Cookie XSRF-TOKEN (readable by JS)
    B->>N: POST /api/auth/login {email,password} + X-XSRF-TOKEN
    N->>S: proxy
    S->>D: load admin_users, BCrypt verify
    S->>D: create row in spring_session
    S-->>B: Set-Cookie SESSION (HttpOnly, Secure, SameSite=Lax) + new XSRF-TOKEN
    B->>N: GET /api/admin/projects (cookie sent automatically)
    N->>S: proxy
    S-->>B: 200 JSON
```

- **Why sessions, not JWT:** single admin, single backend; server-side sessions can be revoked instantly and never expose a token to JavaScript. Spring Session JDBC keeps sessions in PostgreSQL so a Railway redeploy does not log you out.
- **Why the rewrite proxy:** the browser only ever talks to `yourdomain.com`, so the `SESSION` cookie is first-party and `SameSite=Lax` works. No cross-site cookies, minimal CORS. (Alternative: host the API on `api.yourdomain.com` and set cookie domain `.yourdomain.com`; documented as fallback.)
- **CSRF:** `CookieCsrfTokenRepository.withHttpOnlyFalse()`, header `X-XSRF-TOKEN`, required on all `POST/PUT/PATCH/DELETE` except `/api/public/contact` (which is anonymous, rate limited and has no session to abuse) and `/api/webhooks/github` (signature-verified).
- **URL rules:** `/api/public/**`, `/api/auth/login`, `/api/auth/csrf`, `/actuator/health` → permitAll; `/api/admin/**`, `/api/auth/me`, `/api/auth/logout`, `/api/auth/password` → `hasRole('ADMIN')`; everything else denied.
- **Login protection:** in-memory rate limiter (Bucket4j), 5 attempts / 15 min per IP + per email; generic error message; constant-time comparison via BCrypt.
- **Session:** idle timeout 8 h, session id rotated on login, invalidated on logout and password change.
- **Bootstrap:** `AdminBootstrap` (ApplicationRunner) creates the admin from `ADMIN_EMAIL` / `ADMIN_INITIAL_PASSWORD` only if `admin_users` is empty. Change the password after first login.
- **Frontend guard:** `proxy.ts` redirects to `/admin/login` if the `SESSION` cookie is absent. This is UX only; the backend is the real gate. The dashboard layout also calls `/api/auth/me` and redirects on 401.
- **Security headers** (set by Next.js for pages, Spring for API): HSTS, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, `frame-ancestors 'none'`, a CSP allowing Cloudinary images and Vercel Analytics.

## 5. File and media handling

1. Admin selects a file in the dashboard → `POST /api/admin/media` (multipart).
2. Backend checks size (images ≤ 5 MB, PDFs ≤ 10 MB) and real type by magic bytes (JPEG, PNG, WebP, PDF only).
3. Backend uploads to Cloudinary into folder `sreemanos/{purpose}` and stores a `media_assets` row (public id, secure URL, type, bytes, dimensions, alt text).
4. Content rows reference `media_assets.id`. Deleting content does not delete the asset immediately; an admin "unused media" cleanup (V2) removes orphans.
5. Images are delivered through Cloudinary transformations (`f_auto,q_auto,w_…`) and Next.js `<Image>` with `res.cloudinary.com` allowed.

Cloudinary note: new accounts block PDF delivery by default. Enable "Allow delivery of PDF and ZIP files" in Cloudinary security settings, or store resumes/certificates as `raw` resources. Verify this in Phase 7 before relying on it.

## 6. GitHub integration design (V2)

### 6.1 Data ownership

| Field | Source of truth | Overwritten by sync? |
|---|---|---|
| Project title, summary, body, category, images, status, featured | `projects` (admin) | Never |
| Project technologies | `project_technologies` (admin; prefilled on import) | Never |
| Repo name, description, URL, language, languages, topics, stars, forks, pushed/updated dates, archived, fork | `github_repositories` | Yes, every sync |
| Public project page "GitHub stats" | Read live from the linked `github_repositories` row | — |

Sync only ever writes to `github_repositories` and `github_sync_logs`.

### 6.2 Sync algorithm

```text
synchronize(trigger):
  acquire lock (pg_try_advisory_lock) or return 409 "sync already running"
  log = insert github_sync_logs(status=RUNNING, trigger)
  repos = GET /users/{username}/repos?type=owner&sort=updated&per_page=100  (follow Link: rel="next")
          with If-None-Match ETag; 304 → nothing changed, finish
  for each repo:
     row = find by github_id (stable across renames)
     if none: insert with review_state=NEW (forks: review_state=IGNORED by default) ; added++
     else: update metadata ; if pushed_at changed → refetch /languages ; updated++
  rows whose github_id was not returned → mark removed_at = now (never delete, never touch linked project) ; removed++
  log.status = SUCCESS, counts, finished_at ; release lock
on error: log.status = FAILED, error_message (truncated) ; release lock ; rethrow for scheduled job logging
```

- Scheduler: `@Scheduled(cron = "0 0 */6 * * *", zone = "UTC")`. The advisory lock makes it safe if the service is ever scaled to more than one instance.
- Auth: optional fine-grained personal access token (public repositories, read-only metadata) in `GITHUB_TOKEN`. Without it the limit is 60 requests/hour; with it 5,000. Send `Accept: application/vnd.github+json` and `X-GitHub-Api-Version`.
- HTTP client: Spring `RestClient` with connect/read timeouts and retry on 5xx / secondary rate limit (respect `Retry-After`, `X-RateLimit-Reset`).

### 6.3 Review and import

- Review states: `NEW` → `IMPORTED` or `IGNORED` (ignored can be restored to `NEW`).
- `POST /api/admin/github/import/{id}` creates a `DRAFT` project: title from repo name (humanised), unique slug, summary from description, `github_url`, technologies matched/created from languages + topics, `github_repository_id` link. Sets repo to `IMPORTED`. Admin then edits and publishes as usual.
- README is fetched on demand for the admin preview only (and as AI input in V2), never published automatically.

### 6.4 Webhooks (after scheduled sync is stable)

`POST /api/webhooks/github` verifies `X-Hub-Signature-256` (HMAC-SHA256 with `GITHUB_WEBHOOK_SECRET`, constant-time compare) before parsing; handles `repository` and `push` by syncing that single repository. Idempotent via `X-GitHub-Delivery` id.

## 7. Deployment architecture

```mermaid
flowchart LR
    subgraph Vercel
      FE[Next.js]
    end
    subgraph Railway
      BE[Spring Boot container]
      PG[(PostgreSQL)]
    end
    FE -- "/api/* rewrite" --> BE
    BE --> PG
    BE --> CLD[Cloudinary]
    BE --> GHA[GitHub API]
    BE -- revalidate --> FE
    GIT[GitHub repo] -- push main --> Vercel
    GIT -- push main --> Railway
```

| Component | Platform | Notes |
|---|---|---|
| Frontend | Vercel | Preview deployments per branch; production on `main` |
| Backend | Railway (Dockerfile, layered JAR, JRE 21) | Must stay always-on for the scheduler; health check `/actuator/health` |
| Database | Railway PostgreSQL or Neon | Enable automated backups; Flyway migrates on start-up |
| Media | Cloudinary | Folders per purpose |
| Source | GitHub monorepo (`frontend/`, `backend/`, `documentation/`) | CI: GitHub Actions runs backend tests + frontend lint/typecheck/build on PRs |

### 7.1 Environment variables

| Variable | Where | Purpose |
|---|---|---|
| `BACKEND_URL` | Vercel | Rewrite target for browser `/api/*` |
| `BACKEND_INTERNAL_URL` | Vercel | Server-side fetch base (same value unless private networking) |
| `REVALIDATE_SECRET` | Vercel + Railway | Shared secret for `/internal/revalidate` |
| `NEXT_PUBLIC_SITE_URL` | Vercel | Canonical URLs, sitemap |
| `DATABASE_URL` / `SPRING_DATASOURCE_*` | Railway | PostgreSQL |
| `ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD` | Railway | First-run admin bootstrap |
| `FRONTEND_URL` | Railway | CORS allow-list, revalidation target |
| `CLOUDINARY_URL` | Railway | Media uploads |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM`, `CONTACT_NOTIFY_TO` | Railway | Contact notifications (optional; messages are stored either way) |
| `CONTACT_IP_SALT` | Railway | Salt for the stored hash of contact senders' IPs |
| `NEXT_PUBLIC_SITE_NAME` | Vercel | Site name shown before the profile is first saved |
| `GITHUB_USERNAME`, `GITHUB_TOKEN`, `GITHUB_WEBHOOK_SECRET` | Railway | V2 integration |

No `.env` files are committed; `.env.example` files list names only.

## 8. Architectural problems found in the original plan, and resolutions

| # | Problem | Resolution |
|---|---|---|
| 1 | Cookie auth across `vercel.app` and `railway.app` domains is cross-site: browsers block or restrict third-party cookies, and `SameSite=None` invites CSRF | Proxy `/api/*` through Vercel rewrites (first-party cookies) + CSRF tokens (§4) |
| 2 | Statically generated pages do not change when content is published | On-demand revalidation by cache tag, triggered after commit (§2.2, §3.1) |
| 3 | Security is scheduled for Phase 7, but the admin dashboard and admin APIs are built in Phases 3–5, leaving write APIs open for weeks | Move authentication into Phase 3; every admin endpoint is protected from the moment it exists. Phase 7 keeps uploads and hardening |
| 4 | V1/V2 scope says GitHub integration is V2, but the 14-day timeline schedules it on days 11–12 before deployment | Ship V1 first (deploy on day ~11), then GitHub sync as V2 (see roadmap) |
| 5 | Sync could overwrite curated content | Separate `github_repositories` table; sync never writes to `projects` (§6.1) |
| 6 | GitHub unauthenticated rate limit is 60/hour; fetching languages for every repo every 6 h burns it | Optional token, ETag conditional requests, languages refetched only when `pushed_at` changes |
| 7 | `@Scheduled` runs on every instance if scaled out | PostgreSQL advisory lock around sync |
| 8 | No defined way to create the first admin, and an open `/register` would be a hole | Env-var bootstrap only when table is empty; no registration endpoint |
| 9 | "Rich text" editors store HTML → stored XSS risk | Store Markdown; render with a sanitising pipeline (e.g. `react-markdown` without raw HTML) |
| 10 | Changing a slug breaks shared links and SEO | V1: slug is editable only while `DRAFT`; changing a published slug requires explicit confirmation. V2: `slug_redirects` table |
| 11 | Achievements are "published" in Scenario 2 but the schema had no status for them | Status column on all visitor-facing content tables |
| 12 | EmailJS sends from the browser with a public key, and messages would not be stored | Backend contact endpoint, stored + emailed, rate limited, honeypot |
| 13 | Cloudinary blocks PDF delivery on new accounts | Enable the setting or use `raw` resource type; verify before Phase 7 sign-off |
| 14 | `TIMESTAMP` without time zone in the example schema causes off-by-hours bugs between Railway (UTC) and local dev (IST) | Use `TIMESTAMPTZ` everywhere |
| 15 | Railway free/trial plans may sleep idle services, which stops the scheduler | Use an always-on plan for the backend, or move the sync trigger to a GitHub Actions cron that calls a protected endpoint |
| 16 | Custom analytics table duplicates Vercel Analytics in V1 | Use Vercel Analytics in V1; add project view counts in V2 only if needed |

## 9. Development roadmap

| Phase | Scope | Exit criteria |
|---|---|---|
| 1 | Requirements, architecture, schema, API contract, UI design (this set of documents) | **Owner approval** |
| 2 | Next.js public portfolio with mock JSON matching DTOs | All public pages responsive, Lighthouse ≥ 90 locally, no hardcoded content in components |
| 3 | Spring Boot skeleton, Flyway V1 schema, **auth (session + CSRF + bootstrap)**, profile/projects/skills/experience/education/achievements modules | Integration tests green; endpoints match `API_CONTRACT.md`; Postman/Bruno collection committed |
| 4 | Frontend ↔ backend integration, revalidation hook, contact form | Mock data deleted; publishing in DB updates the live page |
| 5 | Admin dashboard: login, overview, CRUD screens, activity log, messages | Every V1 admin requirement usable end-to-end |
| 6 | Media uploads (Cloudinary), resume manager, hardening (rate limits, headers, CSP) | Upload validation tests; security checklist passed |
| 7 | Testing, SEO (sitemap, OG), CI, deployment | **V1 live** on the real domain |
| 8 | V2: GitHub sync, review queue, import, scheduler, sync logs; then webhooks, blog, AI draft | FR-G1…G6 pass with a real GitHub account |

Suggested pacing (AI-assisted, aggressive, not a guarantee): Phase 1 day 1 · Phase 2 days 2–3 · Phase 3 days 4–6 · Phase 4 day 7 · Phase 5 days 8–9 · Phase 6 day 10 · Phase 7 day 11 · Phase 8 days 12–14+.
