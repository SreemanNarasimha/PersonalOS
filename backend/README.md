# SreemanOS backend

Spring Boot 4.2 API for the portfolio, admin dashboard and (later) GitHub sync. Java 21, Maven, PostgreSQL 17, Flyway.
The contract it implements is [`documentation/API_CONTRACT.md`](../documentation/API_CONTRACT.md).

## Run locally

No Docker or installed PostgreSQL needed:

```powershell
.\mvnw.cmd spring-boot:test-run
```

This starts PostgreSQL 17 on port 54329 (data kept in `.local/pgdata`, git-ignored) and the API on
<http://localhost:8080>. If `ADMIN_EMAIL` / `ADMIN_INITIAL_PASSWORD` are not set, the first start creates
`admin@localhost.test` with a random password printed once in the console. To start over, stop the app and
delete `.local/`.

To use your own PostgreSQL instead, set the variables in [`.env.example`](.env.example) and run
`.\mvnw.cmd spring-boot:run`.

### With the frontend

1. Pick a random secret and set it as `REVALIDATE_SECRET` both here (with `FRONTEND_URL=http://localhost:3000`) and in
   `frontend/.env.local` (with `BACKEND_URL` and `BACKEND_INTERNAL_URL` = `http://localhost:8080`).
2. Start the backend, then load sample content: from the repository root, set `SEED_ADMIN_EMAIL` and
   `SEED_ADMIN_PASSWORD` and run `node scripts/seed-local.mjs`. It works only against a local URL and refuses to run
   twice. It writes the confirmed facts plus visible placeholders.
3. Build and start the frontend (`npm run build` then `npm run start`; the build reads every page from the API).
   After an admin change, the backend calls `/internal/revalidate` and the page shows the change on the next request.

## Test

```powershell
.\mvnw.cmd test
```

Integration tests run against a real embedded PostgreSQL 17 with the Flyway migrations, Hibernate schema
validation, the real security filter chain and JDBC sessions.

## API collection

[`api-collection/`](api-collection) is a [Bruno](https://www.usebruno.com/) collection. Open it in Bruno, select
the **local** environment, set the secret `adminPassword`, and run the folders in order (1 Auth → 4 Cleanup).
The CSRF token is handled by the collection script. "Send contact message" is limited to 3 per hour per IP, so a
fourth run of the collection within the hour gets 429 there (restart the backend to reset it).

## Layout

```text
src/main/java/com/sreeman/portfolio/
├── config/        SecurityConfig, SessionConfig, AppProperties (app.* settings)
├── security/      admin user, login/logout/password, rate limiter, bootstrap
├── common/        base entities, Problem Details errors, activity log, revalidation events, paging, slugs
└── modules/       profile, projects, technologies, skills, experience, education, achievements, media, contact, dashboard
src/main/resources/db/migration/   V1 core schema, V2 Spring Session tables
```

## Security notes

- Session cookie `SESSION`: HttpOnly, SameSite=Lax, Secure with the `prod` profile. Sessions live in PostgreSQL.
- CSRF: `XSRF-TOKEN` cookie, echoed in the `X-XSRF-TOKEN` header on every write. Rotated at login.
- Passwords: BCrypt (strength 12). Login failures are limited to 5 per 15 minutes per IP and per email.
- There is no sign-up endpoint. The only admin comes from the bootstrap environment variables.
- Contact form: no CSRF (anonymous, no session), 3 attempts per hour per IP, honeypot field, single-line name and
  subject (safe in email headers). Only a salted hash of the IP is stored. Email notification is optional.
- Both rate limits key on the client IP. Behind the hosting proxy (`prod` profile, forwarded headers trusted), the
  backend must not also be reachable directly, or a caller could send their own `X-Forwarded-For` and pick any IP.
  The limits are in memory: they reset on restart and are per instance.
