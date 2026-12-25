# SreemanOS

A dynamic personal portfolio platform with three parts: a **public portfolio**, a private **admin dashboard** for managing content, and an **integration engine** that finds GitHub repositories and puts them in a review queue.

> The portfolio is the product, the dashboard is the CMS, and GitHub is an external data source.

## Repository layout

```text
.
├── frontend/        # Next.js (public site + /admin), created in Phase 2
├── backend/         # Spring Boot API, created in Phase 3
├── documentation/
│   ├── PROJECT_REQUIREMENTS.md   # scope, decisions, open questions
│   ├── SYSTEM_ARCHITECTURE.md    # architecture, auth, GitHub sync, deployment, roadmap
│   ├── DATABASE_SCHEMA.md        # ER diagram + Flyway migrations
│   ├── API_CONTRACT.md           # frontend ↔ backend contract
│   ├── UI_DESIGN.md              # design system and screen layouts
│   └── DEVELOPMENT_PROGRESS.md   # status log, updated every phase
└── README.md
```

## Stack

| Layer | Technology |
|---|---|
| Frontend | Next.js, TypeScript, Tailwind CSS, shadcn/ui, Framer Motion, TanStack Query, React Hook Form, Zod |
| Backend | Java 21, Spring Boot 4.x, Spring Security, Spring Session JDBC, Spring Data JPA, Flyway, Maven |
| Database | PostgreSQL |
| Integrations | GitHub REST API, Cloudinary, SMTP/email provider, Vercel Analytics |
| Hosting | Vercel (frontend), Railway (backend + PostgreSQL) |

## Status

Phases 1–8 are complete except webhooks, blog and AI draft (see DEVELOPMENT_PROGRESS.md), and nothing is deployed yet: architecture, the public portfolio, the Spring Boot API, the two connected (database content, revalidation, contact form) and the admin dashboard at /admin. Deployment steps: [documentation/DEPLOYMENT.md](documentation/DEPLOYMENT.md). See [documentation/DEVELOPMENT_PROGRESS.md](documentation/DEVELOPMENT_PROGRESS.md).

- Backend first: `cd backend; .\mvnw.cmd spring-boot:test-run` (see [backend/README.md](backend/README.md#with-the-frontend))
- Sample content for a local database: `node scripts/seed-local.mjs`
- Frontend: `cd frontend; npm run dev` (see [frontend/README.md](frontend/README.md))

## Working rules for AI-assisted development

1. `API_CONTRACT.md` is changed first, then the frontend and backend follow.
2. One small, verifiable task at a time; no unrelated changes.
3. Nothing is called "working" until it has been run and tested.
4. No invented personal facts, projects or achievements.
5. Secrets live only in environment variables; `.env` files are never committed.
