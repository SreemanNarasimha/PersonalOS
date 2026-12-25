# SreemanOS — Frontend

Next.js 16 (App Router, Cache Components) public portfolio. The admin dashboard lives at `/admin` (Phase 5): client screens using TanStack Query, React Hook Form and Zod, guarded by `src/proxy.ts`.

## Run

The site reads all content from the Spring Boot backend, so start that first (see [`../backend/README.md`](../backend/README.md#with-the-frontend)).
Copy `.env.example` to `.env.local` and set `BACKEND_URL`, `BACKEND_INTERNAL_URL` and `REVALIDATE_SECRET`.

```powershell
npm install
npm run dev        # http://localhost:3000
npm run build      # production build: prerenders every page from the API, so the backend must be running
npm run start
npm run lint
npm run typecheck
```

`npm` scripts go through `scripts/next.mjs`. If Windows Application Control blocks Next.js's native compiler (this happened on the first install on this machine), the script switches to the WebAssembly compiler with webpack automatically. On every other machine, including Vercel, it runs Next.js unchanged.

## Structure

```text
src/
├── app/
│   ├── (public)/          # public pages: home, about, projects, projects/[slug], experience, skills,
│   │                      # achievements, education, contact
│   ├── internal/revalidate/route.ts   # on-demand revalidation hook for the backend
│   ├── sitemap.ts, robots.ts, not-found.tsx, layout.tsx, globals.css (design tokens)
├── components/{public,shared,ui}/
├── services/portfolio.ts  # cached ('use cache' + cacheTag) reads from the public API
├── services/contact.ts    # contact form submission (browser → /api rewrite → backend)
├── types/api.ts           # mirrors documentation/API_CONTRACT.md
└── lib/                   # config, labels, utils
```

## Data and caching

- Server-side reads use `BACKEND_INTERNAL_URL` (falls back to `BACKEND_URL`) with a 10-second timeout. The browser only calls `/api/*`, which Next.js rewrites to `BACKEND_URL`.
- Every read is cached for hours and tagged (`API_CONTRACT.md` §6). After an admin change, the backend calls `POST /internal/revalidate` with the shared secret. The route marks the tags stale and then requests the affected pages itself, so they regenerate before the next visitor arrives.
- If the backend is down, pages keep serving the last good version; only the contact form fails, with an error message.
- Before the profile is first saved, the site shows `NEXT_PUBLIC_SITE_NAME` and empty sections.
