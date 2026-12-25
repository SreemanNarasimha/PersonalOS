# SreemanOS — Development Progress

> Update this file at the end of every phase or working session.

## Current phase

**Phase 5: Admin dashboard.** Built and verified in the browser against the real backend (2026-12-17). Phases 6-8 (V1 scope plus GitHub sync) are built; see the Phase 6-8 section below for what was and was not verified.

Phase 5 notes:
- Screens: login, overview, projects (list/search/filter/sort, editor, publish/unpublish/archive, featured, reorder, delete), skills, experience, education, achievements, messages, activity, settings (profile, social links, SEO, password).
- Verified: proxy redirect with `next`; open-redirect guard; wrong password; CRUD and lifecycle changes reaching the public site; 409 slug/duplicate errors; client and server validation; other sessions revoked on password change; expired session redirects to login; logout; mobile drawer and 375 px layouts; keyboard menus and dialogs.
- Deviations: no shadcn/ui (custom primitives and native `<dialog>`); up/down buttons instead of drag (reorder only for projects, skills and education, where order affects the site); sidebar becomes a drawer below 1024 px; unsaved-changes warning via `beforeunload`, back-link and sheet-close confirms; uploads deferred to Phase 6.
- Correction to Phase 4: after a change, public pages update within roughly 1–6 s (the warm-up render). A request arriving during that window can still get the previous version once.

## Completed

### Phase 1: Architecture and documentation (2026-12-17, approved)
Requirements, system architecture, database schema, API contract and UI design documents.

### Phase 2: Public portfolio (2026-12-17)
- `frontend/` scaffolded with Next.js 16.5.3 (App Router, Cache Components, Partial Prefetching), TypeScript, Tailwind CSS 4.
- Design tokens (light/dark, gold accent), Inter / Inter Tight / JetBrains Mono, theme toggle that follows the system theme by default.
- Pages: home, about, projects (filterable by category and technology via the URL), project detail (`/projects/[slug]`, statically generated), experience timeline, skills, achievements (type filter), education, contact, 404, `sitemap.xml`, `robots.txt`.
- Data layer `src/services/portfolio.ts`: every read is cached with `use cache` and tagged with the cache tags from `API_CONTRACT.md` §6. It switches between mock data and the real API with `NEXT_PUBLIC_DATA_SOURCE`.
- `POST /internal/revalidate`: bearer-secret check (constant-time compare), tag allow-list, `revalidateTag(tag, "max")`.
- `/api/*` rewrite to the backend, enabled when `BACKEND_URL` is set.
- Contact form: React Hook Form + Zod mirroring the backend rules, honeypot field, Problem Details error mapping. Simulated in mock mode.
- Security headers: `nosniff`, `Referrer-Policy`, `X-Frame-Options: DENY`, `Permissions-Policy`.
- Accessibility: skip link, landmarks, one `h1` per page, `aria-current` navigation, visible gold focus ring, reduced-motion support, native `<dialog>` lightbox.

**Verified (2026-12-17):** typecheck, lint and build pass; browser checks at 1440 px and 375 px in light and dark mode; filters, contact form validation, mobile menu, 404, `/internal/revalidate` rejecting bad secrets; no console or server errors.
**Not verified:** the successful revalidation path, Lighthouse scores, real Cloudinary images.

### Phase 3: Spring Boot backend (2026-12-17)
- `backend/`: Spring Boot 4.2.0, Java 21 target, Maven wrapper, package `com.sreeman.portfolio`, modules per domain.
- Flyway `V1__core_schema.sql` (from `DATABASE_SCHEMA.md` §4) and `V2__spring_session.sql` (from the Spring Session 4.2.0 jar). Hibernate runs with `ddl-auto: validate`, so every entity is checked against the migrated schema at start-up.
- Auth: Spring Security session login through `AuthController` (`/api/auth/csrf|login|logout|me|password`), sessions stored in PostgreSQL (Spring Session JDBC), session id changed at login, CSRF cookie/header with rotation at login, BCrypt-12, login limiter (5 failures / 15 min per IP and per email → 429 + `Retry-After`), generic "invalid credentials" message, password change signs out the other sessions, admin bootstrapped from `ADMIN_EMAIL` / `ADMIN_INITIAL_PASSWORD` only while `admin_users` is empty. No sign-up endpoint.
- Errors: RFC 9457 Problem Details for every error, including 401/403 from the security layer. Validation errors list `field` paths; wrong types and unknown enum values are field errors too.
- Content modules (public + admin endpoints per `API_CONTRACT.md` §4–5): profile (single row, social links as JSONB), projects (draft/publish/unpublish/archive, featured, ordering, screenshots, slug generation and `confirmSlugChange` protection, category/technology filters), technology catalogue (created from names, case-insensitive), skills (grouped, visibility, ordering, unique per category), experience (current role first, technologies), education, achievements (type filter), dashboard counts and activity feed.
- Every admin change is written to `admin_activity`. Changes that affect public pages publish a `ContentChangedEvent`; after commit it calls the frontend's `/internal/revalidate` (async, 3 attempts). It is skipped when `REVALIDATE_SECRET` is empty.
- `TestPortfolioApplication` + `.\mvnw.cmd spring-boot:test-run`: local run with an embedded PostgreSQL 17 (`backend/.local`, git-ignored) and a random first admin password printed once.
- Bruno API collection in `backend/api-collection/` (secret `adminPassword`, automatic CSRF handling, a status test per request).
- `backend/README.md`, `backend/.env.example`.

**Verified (2026-12-17):**
- `.\mvnw.cmd test`: **46 tests, 0 failures**. Integration tests run against real PostgreSQL 17 with Flyway, schema validation, the real security chain and JDBC sessions. They cover: admin bootstrap (one BCrypt row); CSRF required for login and admin writes; login, `me`, logout and replaying the old session cookie (401); wrong password; validation; rate limit (429 + `Retry-After`); password change invalidating the other session; 401 problem JSON for anonymous admin calls; the full project lifecycle (draft hidden publicly, publish, filters, featured/order, slug conflicts and confirmed slug change, technology order, screenshots, unpublish/archive/delete, admin search with paging and sorting, revalidation tags published); profile, skills, experience, education and achievements; dashboard counts and activity. Unit tests cover slug generation and the rate limiter.
- Started the real app (Tomcat on 8080 + local PostgreSQL) and ran 21 HTTP checks with `curl`. All passed, including the `Set-Cookie` attributes (`SESSION` is `HttpOnly; SameSite=Lax`, `XSRF-TOKEN` rotated at login) and the security headers (`Content-Security-Policy: default-src 'none'`, `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`).

**Not verified yet:**
- The Bruno collection has not been run in Bruno. The same requests passed via `curl`, but the `.bru` files and the CSRF script were not executed.
- ~~The successful revalidation call to the frontend~~ (verified in Phase 4).
- A production-like PostgreSQL (non-embedded) and the `prod` profile (Secure cookie, forwarded headers).

**Bugs found and fixed by the tests:**
- Spring Session copied cookie attributes from the servlet container, so `SESSION` lacked `HttpOnly`/`SameSite` outside an embedded server. `SessionConfig` now sets them explicitly.
- New screenshot rows had no id in the response (fixed with a flush).
- Jackson 3 rejects a missing primitive `boolean`, so `openToWork` is now optional.

### Phase 4: Frontend ↔ backend integration (2026-12-17)
- **Contact endpoint** (`modules/contact`): `POST /api/public/contact` → `202`. Validation mirrors the form; name and subject must be one line (safe in email headers). It allows 3 attempts per hour per IP (sliding window, `common/ratelimit/SlidingWindowLimiter`), and every attempt counts. A filled honeypot gets `202` with nothing stored. Only a salted SHA-256 hash of the IP is kept.
- **Email notification** (`ContactNotifier`): after commit and asynchronously, it sends a plain-text email over SMTP (STARTTLS) with the visitor in `Reply-To`. It is enabled only when `SMTP_HOST`, `CONTACT_NOTIFY_TO` and `MAIL_FROM` are set. On success it sets `notified`; a failure is logged and the message stays stored. The mail health check is off, so an SMTP outage does not mark the API as down.
- **Admin messages**: list (state filter, newest first), get, change state, delete (activity-logged).
- **Frontend**: mock data and `NEXT_PUBLIC_DATA_SOURCE` removed; `src/mocks` deleted. Every read goes to the API with a 10 s timeout. Before the profile exists (`404`), the site uses `NEXT_PUBLIC_SITE_NAME` and empty sections. The contact form posts through the `/api` rewrite.
- **Revalidation**: `/internal/revalidate` marks tags stale (`"max"` profile). It then requests the affected pages itself with `after()`, so they regenerate in the background before a visitor arrives.
- `scripts/seed-local.mjs`: loads the confirmed facts and visible placeholders (from the old mock file) into a local backend through the admin API. It refuses non-local URLs and a second run, and reads credentials from environment variables.
- `.env.example` files, both READMEs, `API_CONTRACT.md` (`ContactRequest` rules, `ContactMessage`), the Bruno collection (send, list, mark read, delete message).

**Verified (2026-12-17):**
- `.\mvnw.cmd test`: **54 tests, 0 failures**, 8 of them new. Contact: 202 + stored row with hashed IP; honeypot stores nothing; validation including multi-line names; 429 + `Retry-After` on the 4th attempt; admin list/filter/state/delete with 401 when anonymous. Notifier: sends the expected email and marks `notified`; disabled without configuration; SMTP failure leaves the message unnotified.
- Ran the real backend (embedded PostgreSQL, shared `REVALIDATE_SECRET`), seeded it, and ran `npm run build` against it: all 18 routes built and all four project pages were prerendered from the API. Then, with `npm run start`:
  - every public page renders database content; unknown project slugs show "not found" with `noindex`;
  - the contact form in the browser → `202` through the rewrite, and the message is stored (`UNREAD`, `notified=false` because no SMTP is configured);
  - **changing a project's summary through the admin API appears on the very first request** to `/projects/lumora`, `/projects` and `/`. The backend logged `Revalidated frontend tags [project:lumora, projects, technologies]`;
  - with the backend stopped, every page still returns `200` with the last good content, and the contact form shows "Your message could not be sent".

**Not verified:**
- Real email delivery: no SMTP provider is configured yet, so only the mocked-sender test covers sending.
- The new Bruno requests have not been run in Bruno (same limitation as Phase 3).
- `npm run dev` against the API was not re-checked after the change; the production build and server were.

**Found and fixed:**
- With `revalidateTag(tag, "max")` alone, the first visitor after a change still got the old page. Switching to `{ expire: 0 }` fixed that but made `/projects` return `500` when the backend was down right after a change. The final design keeps `"max"` and warms the affected pages itself (see above); both cases were re-tested.

## Deviations from the plan

| Plan | Actual | Reason |
|---|---|---|
| Mock JSON files in `src/mocks/*.json` | One typed file, `src/mocks/data.ts` (deleted in Phase 4; its content moved to `scripts/seed-local.mjs`) | The compiler checks mocks against the API types |
| Contact via a transactional email provider's API | Plain SMTP (`spring-boot-starter-mail`) | Works with any provider (Brevo, Resend, Gmail app password) without provider-specific code; the owner has not chosen one yet |
| shadcn/ui from the start | Small custom primitives for the public site and the admin (native <dialog>, own menu/tabs) | Fewer dependencies; accessibility checked by hand in Phase 5 |
| `framer-motion` | `motion` (`motion/react`) | Framer Motion's current package name |
| TanStack Query | Installed in Phase 5, admin only | The public site stays server-rendered |
| `middleware.ts` for the admin guard | Will be `proxy.ts` | Renamed in Next.js 16 |
| Testcontainers PostgreSQL | zonky `embedded-postgres` (real PostgreSQL 17 binaries, test scope only) | Docker is not installed on the dev machine. Tests still use real PostgreSQL, not H2 |
| Media, resumes and contact in Phase 3 | Media is read-only (entities can reference assets); uploads, resumes and `POST /api/public/contact` move to Phases 4 and 6 | They need Cloudinary and an email provider; `resumeAvailable` is `false` until then |
| `@WebMvcTest` slices for controllers | Full `@SpringBootTest` + MockMvc | One shared context tests the real security chain and database together; the whole suite takes under a minute |
| `RestClient.Builder` bean | `RestClient.builder()` in the revalidation listener | Boot 4 moved that auto-configuration into a separate module that this app does not otherwise need |

## Pending

### Owner input still needed (blocks real content, not development)
Open questions in `PROJECT_REQUIREMENTS.md` §9:
- headline wording; about-page story; location; public email; social links; "open to work" flag
- Lumora's category and technologies (taken from the planning document's example; to confirm)
- summaries and technologies for Asset Management System, HRMS and the SSE project
- **KodNest internship start date** and bullet points (the seed script and the Bruno collection use placeholders)
- skills list; achievements; portrait and project screenshots
- SMTP provider and the address that should receive contact notifications

### Next phases
- [x] Phase 3: backend scaffold, Flyway V1/V2, auth, core content modules
- [x] Phase 4: frontend on the API, end-to-end revalidation, `POST /api/public/contact` (rate limit, honeypot, email notification), `src/mocks` deleted
- [x] **Phase 5:** admin dashboard
- [x] Phase 6: media uploads (local disk + Cloudinary), resume manager, upload hardening
- [x] Phase 7: OG image, CI workflow, deployment guide (not deployed: needs your accounts)
- [x] Phase 8: GitHub sync + review queue + import to draft, webhooks, blog, optional AI draft (see "Phase 8 completion" below)
- [ ] Deployment (needs your accounts)

## Pinned versions

| Package | Version |
|---|---|
| Node.js (local) | 26.13.0 |
| next / @next/swc-wasm-nodejs | 16.5.3 |
| react / react-dom | 19.3.1 |
| tailwindcss / @tailwindcss/postcss | 4.3.3 |
| typescript | 5.9.3 |
| motion | 15.0.3 |
| zod | 4.6.7 |
| react-hook-form | 7.93.0 |
| next-themes | 0.4.6 |
| react-markdown | 10.1.0 |
| JDK (local) | 25.0.5 LTS (target 21) |
| Spring Boot | 4.2.0 (Framework 7.1.0, Security 7.2.0, Session 4.2.0) |
| Hibernate ORM | 7.4.15 |
| Flyway | 12.11.0 |
| Jackson | 3.1.8 (`tools.jackson`) |
| PostgreSQL JDBC | 42.7.14 |
| embedded-postgres (tests/local) | 2.1.0, PostgreSQL 17.12 binaries |

## Known issues / risks

- **Windows Application Control** blocked `next-swc.win32-x64-msvc.node` right after install. It loaded later. `scripts/next.mjs` falls back to WebAssembly + webpack if it happens again. `sharp` failed a direct load test; recheck once real images exist (Phase 6).
- The login rate limiter is in memory: fine for the single backend instance planned, but limits reset on restart and are not shared between instances.
- Behind a proxy, the login and contact limiters key on the client IP only when the `prod` profile trusts `X-Forwarded-For`; confirm Railway's proxy setup at deployment. The backend must then be reachable only through that proxy, or a caller can set their own `X-Forwarded-For` and get around both limits.
- `npm run build` needs the backend running (pages are prerendered from the API). Phase 7's CI and Vercel builds must reach the production API.
- When the backend restarts with an empty `CONTACT_IP_SALT`, stored IP hashes change; set the variable in production.
- Cloudinary PDF delivery must be enabled or handled as `raw` before the resume feature can be relied on.
- The Railway plan must keep the backend always-on for the scheduler (or use a GitHub Actions cron trigger).

## Phases 6-8 notes

**Built and tested (backend: 65 integration tests pass; frontend typecheck, lint and production build clean; admin flows checked in the browser):**
- Uploads: `POST /api/admin/media` validates by magic bytes (JPEG/PNG/WebP images up to 5 MB, PDF up to 10 MB), requires alt text for images, stores under a random name. Local-disk storage by default, served at `/api/public/media/files/...` with nosniff and a locked-down CSP. Image fields in the project, profile, experience, education and achievement editors.
- Resume manager (`/admin/resume`): upload PDFs, one active at a time, active one cannot be deleted. `GET /api/public/resume` returns `{label,url,updatedAt}`; the site nav shows the button only when one is active.
- GitHub (`/admin/github`): sync public owned repos of `GITHUB_USERNAME` (daily 03:00 and on demand), review queue, ignore/restore, import as a DRAFT project. Nothing is ever auto-published. Tested with a stubbed GitHub client.
- Phase 7: `/opengraph-image` (name + headline), `.github/workflows/ci.yml`, `documentation/DEPLOYMENT.md`.

**Not verified / not built:**
- Cloudinary uploads (signature is implemented; needs your keys), real GitHub sync (needs `GITHUB_USERNAME`), the repo list UI with real rows (only the empty and unconfigured states were seen in the browser), actual deployment.
- Skill icon upload (skills still keep an existing icon id), per-project screenshot galleries, GitHub webhooks, blog, AI draft, ETag caching, per-repo language stats, `linkedProjectId` in the repository JSON.
- Local uploads sit on disk: on a host with an ephemeral filesystem use Cloudinary or mount a volume.
- Settings screen note: `settings.tsx` was rebuilt from the session history after an editing accident; it passes typecheck, lint and the build, but retest the Settings page once.

## Phase 8 completion, notebook redesign and fixes

**Built and tested (backend integration tests; frontend typecheck, lint and production build clean):**
- Blog: Flyway `V4__blog.sql`, `/api/public/blog` (paged, `?tag=`), `/api/public/blog/{slug}`, `/api/public/blog/slugs`, admin CRUD plus publish/unpublish/archive at `/api/admin/blog`. Reading time is computed on the server. Public `/blog`, `/blog/[slug]` and an RSS feed at `/blog/feed.xml`. The Blog link in the site nav and the sitemap entries appear only once a post is published. Admin screen: Blog.
- GitHub webhook: `POST /api/webhooks/github`. The HMAC-SHA256 signature (`X-Hub-Signature-256`, secret `GITHUB_WEBHOOK_SECRET`) is checked on the raw body in constant time before anything else. `ping` answers pong, `repository` and `push` start a normal full sync (new repos still land in the review queue), repeated delivery ids are ignored. Unconfigured secret answers 503.
- AI draft (optional): with `ANTHROPIC_API_KEY` set on the backend, the GitHub screen shows "Import with AI draft". It sends only the repository description, topics, language and README, with instructions not to invent anything, and the result is always saved as a DRAFT project. The key never reaches the browser. Only the response parsing and the unconfigured state are covered by tests; no call to the live API has been made.
- Public pages show a friendly error page (with a retry button) when the backend is down and nothing is cached, instead of a raw 500.
- Admin layout opts out of the dev-only "instant navigation" check. `scripts/dev-backend.ps1` starts the local backend with the revalidation secret from `frontend/.env.local`, so admin edits refresh the public site.
- The site was redesigned in the Field Notebook style (public pages and admin), with a hero photo card, brand-icon skills carousel, experience roadmap and a Home link.

**Not verified:** the new blog pages and admin editor in a browser against a freshly started backend (restart the backend to apply `V4`); a real call to the AI service; a real GitHub webhook delivery.

**Still not built:** skill icon upload (the site uses brand icons automatically), per-project screenshot gallery editor in the admin (the API exists), ETag caching, per-repo language stats, `linkedProjectId` in the repository JSON, single-repository webhook sync (the webhook runs a full sync).