# SreemanOS — Project Requirements

> Status: **Draft for approval** · Phase 1 · Last updated 2026-12-17
> Owner: Sreeman Narasimha

## 1. Product summary

SreemanOS is a personal portfolio platform made of three cooperating systems:

| System | Audience | Purpose |
|---|---|---|
| Public Portfolio | Recruiters, visitors | Presents published content: profile, projects, skills, experience, achievements, education, blog, resume |
| Admin Dashboard | Owner only | Manages all content without touching frontend code |
| Integration Engine | Internal | Pulls metadata from GitHub (and later other services) into a review queue |

Guiding rule: **the frontend is a presentation layer, the backend owns content, GitHub is an external data source — never the source of truth.**

## 2. Decisions taken in this document

These were open recommendations in the original plan. They are adopted here as defaults; change them before Phase 2 if you disagree.

| # | Decision | Adopted value |
|---|---|---|
| D1 | Public portfolio design | Minimalist, black/white foundation, one warm gold accent, editorial typography, restrained motion (see `UI_DESIGN.md`) |
| D2 | Admin dashboard design | SaaS layout: dark sidebar, light content area, data tables, stat cards, form-based editors |
| D3 | GitHub integration | Scheduled discovery every 6 hours + manual "Sync now"; manual review; nothing is published automatically |
| D4 | Architecture | Modular monolith (one Spring Boot app), one Next.js app with `(public)` and `admin` route groups |
| D5 | Auth | Server-side session in an HttpOnly cookie (Spring Session JDBC), CSRF-protected, single `ADMIN` role, no public sign-up |
| D6 | API routing | Browser calls `/api/*` on the frontend domain; Vercel rewrites proxy to the backend. Cookies stay first-party |
| D7 | Content freshness | Public pages use static generation + on-demand revalidation triggered by the backend on publish |
| D8 | Migrations | Flyway from day one (schema is never created by Hibernate `ddl-auto`) |
| D9 | Rich text | Stored as Markdown, rendered and sanitised on the frontend |
| D10 | Analytics | Vercel Analytics for traffic in V1; no custom analytics tables until V2 |
| D11 | Contact form | Handled by the backend: stored in `contact_messages`, notification email sent via an SMTP/transactional provider. No EmailJS keys in the browser |
| D12 | Java version | Compile target Java 21 (as planned). JDK 25 is installed locally and can build a Java 21 target; switching the target to 25 LTS is an option |

## 3. Users and roles

| Role | How they authenticate | Can do |
|---|---|---|
| Visitor | None | Read published content, download active resume, send a contact message |
| Admin | Email + password, session cookie | Everything in the dashboard |

There is exactly one admin account in V1. It is created at first start-up from environment variables (`ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD`); there is no registration endpoint.

## 4. Content lifecycle

Every visitor-facing content type that the admin creates has a status:

```
DRAFT ──publish──▶ PUBLISHED ──archive──▶ ARCHIVED
  ▲                    │                     │
  └──────unpublish─────┘◀─────restore────────┘
```

- Only `PUBLISHED` rows are returned by `/api/public/**`.
- New content is always created as `DRAFT`.
- Applies to: projects, achievements, experience, education, blog posts. Skills use a simple `visible` flag (they have no meaningful draft stage). Resumes use an `active` flag (exactly one active).

## 5. Functional requirements — V1

### 5.1 Public portfolio

| ID | Requirement |
|---|---|
| FR-P1 | Home page: hero (name, headline, short intro, CTA buttons), featured projects, skills summary, latest experience, contact CTA |
| FR-P2 | About page: long-form bio (Markdown), photo, location, social links |
| FR-P3 | Projects list with filter by category and technology; featured first, then by display order |
| FR-P4 | Project detail page at `/projects/{slug}`: title, summary, Markdown body, technologies, screenshots gallery, GitHub/live links, GitHub stats when linked |
| FR-P5 | Skills page grouped by category, with optional proficiency level |
| FR-P6 | Experience timeline |
| FR-P7 | Achievements list (certifications, awards, hackathons) with certificate preview/link |
| FR-P8 | Education list |
| FR-P9 | Contact form (name, email, subject, message) with validation, honeypot field and rate limiting |
| FR-P10 | "Download Resume" button always points at the active resume |
| FR-P11 | SEO: per-page title/description, Open Graph tags, `sitemap.xml`, `robots.txt`, canonical URLs |
| FR-P12 | Fully responsive (≥ 360 px), keyboard accessible, respects `prefers-reduced-motion` |
| FR-P13 | Friendly 404 page for unknown or unpublished slugs |

### 5.2 Admin dashboard

| ID | Requirement |
|---|---|
| FR-A1 | Login page; failed attempts are rate limited; session expires after inactivity (default 8 h) |
| FR-A2 | Overview: counts (projects by status, achievements, unread messages, repositories awaiting review), last GitHub sync, recent admin activity |
| FR-A3 | Projects: list (search, filter by status), create, edit, delete, publish, unpublish, archive, feature toggle, reorder, upload thumbnail and screenshots |
| FR-A4 | Skills: CRUD, categories, reorder, visibility toggle |
| FR-A5 | Achievements: CRUD, status, certificate upload (image or PDF) |
| FR-A6 | Experience: CRUD, status, reorder |
| FR-A7 | Education: CRUD, status, reorder |
| FR-A8 | Resume: upload PDF, list versions, set active, delete inactive versions |
| FR-A9 | Profile settings: name, headline, bio, photo, location, email shown publicly, social links, SEO defaults |
| FR-A10 | Contact messages: list, read, mark read/archived, delete |
| FR-A11 | Change own password |
| FR-A12 | Every successful content change is written to the activity log |

### 5.3 Backend

| ID | Requirement |
|---|---|
| FR-B1 | REST API exactly as specified in `API_CONTRACT.md` |
| FR-B2 | All admin endpoints require an authenticated `ADMIN` session and a valid CSRF token for state-changing methods |
| FR-B3 | Bean Validation on every request DTO; errors returned as RFC 9457 Problem Details |
| FR-B4 | File uploads validated by size and real content type, stored in Cloudinary, referenced in `media_assets` |
| FR-B5 | After any publish-affecting change, the backend calls the frontend revalidation hook for the affected cache tags |
| FR-B6 | Health endpoint (`/actuator/health`) for the hosting platform |

## 6. Functional requirements — V2

| ID | Requirement |
|---|---|
| FR-G1 | Configure GitHub username (env var) and optional read-only token |
| FR-G2 | Scheduled sync every 6 h + manual "Sync now"; only one sync runs at a time |
| FR-G3 | New repositories enter the review queue as `NEW`; existing ones get metadata refreshed |
| FR-G4 | Admin can ignore a repository, or import it as a `DRAFT` project prefilled from metadata |
| FR-G5 | Sync never modifies admin-curated project fields (title, description, body, images, status) |
| FR-G6 | Sync history with counts and errors |
| FR-G7 | Webhooks (`repository`, `push`) with HMAC-SHA256 signature verification — after scheduled sync is stable |
| FR-V2-1 | Blog: Markdown posts with draft/publish, tags, reading time, RSS feed |
| FR-V2-2 | GitHub activity visualisation on the public site |
| FR-V2-3 | AI-assisted project draft from README + metadata (never invents features; always lands as `DRAFT`) |
| FR-V2-4 | Per-project page view counts |

## 7. Non-functional requirements

| Area | Requirement |
|---|---|
| Performance | Public pages served statically from the CDN; LCP < 2.5 s on 4G; Lighthouse ≥ 90 for performance, accessibility, SEO |
| Availability | Public site stays readable if the backend is down (static pages already built) |
| Security | BCrypt (cost 12) passwords; secrets only in env vars; HTTPS only; strict CORS; security headers; no tokens in the browser |
| Data | Daily database backups (provider feature); soft references to media so deleting a row never breaks a page mid-build |
| Maintainability | One module per domain, consistent layering, Flyway migrations, unit + integration tests (real PostgreSQL 17, embedded in the test run) |
| Accessibility | WCAG 2.2 AA colour contrast, focus states, alt text required for every uploaded image |

## 8. Out of scope (V1 and V2)

Multi-user/multi-tenant support, comments on blog posts, newsletter, i18n, payments, mobile apps.

## 9. Open questions for the owner

These must be answered with real information. Nothing below will be invented.

1. **SSE project** — what is it (full name, one-line description, repository URL)?
2. For Lumora, Asset Management System and HRMS: repository URLs, live URLs (if any), technologies actually used, and your role.
3. KodNest Technologies internship: dates, title as written on the offer letter, and 3–5 factual bullet points.
4. Certifications/achievements to seed, with issuer and date.
5. Domain name (needed for cookies, CORS, sitemap, Open Graph).
6. Which skills to list, and whether you want proficiency levels shown at all.
7. Public contact email and which social links to show.
8. Preferred transactional email provider for contact notifications (e.g. Resend, Brevo, Gmail SMTP with an app password).
