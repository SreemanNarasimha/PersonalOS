# Deployment

Target: **Vercel** (frontend) + **Azure** (Spring Boot API + PostgreSQL; Railway also works). Nothing here has been
deployed: it needs your own accounts, domain and secrets. The configuration below is what the code expects.
Deploy the backend **first**: the frontend build fetches public content from it, so a Vercel build fails without `BACKEND_URL`.

## 1a. Backend on Azure (Container Apps + PostgreSQL Flexible Server)

The repository has `backend/Dockerfile` (JDK 21, runs with the `prod` profile on port 8080). The variables in the
table under 1b apply unchanged. Replace the `<...>` placeholders. Not yet run end to end, because it needs your subscription.

```powershell
az login
az group create -n sreemanos-rg -l centralindia
# Database (Flexible Server, burstable tier)
az postgres flexible-server create -g sreemanos-rg -n <unique-db-name> -u <db-admin> -p <db-password> `
  --sku-name Standard_B1ms --tier Burstable --storage-size 32 --public-access 0.0.0.0 --database-name portfolio
# Container registry + image build (no local Docker needed)
az acr create -g sreemanos-rg -n <uniqueacrname> --sku Basic --admin-enabled true
az acr build -r <uniqueacrname> -t sreemanos-backend:1 ./backend
# Container Apps environment + app
az containerapp env create -g sreemanos-rg -n sreemanos-env -l centralindia
az containerapp create -g sreemanos-rg -n sreemanos-api --environment sreemanos-env `
  --image <uniqueacrname>.azurecr.io/sreemanos-backend:1 --registry-server <uniqueacrname>.azurecr.io `
  --target-port 8080 --ingress external --min-replicas 1 --max-replicas 1 --cpu 1 --memory 2Gi `
  --secrets db-password=<db-password> admin-password=<admin-password> revalidate=<secret> `
  --env-vars SPRING_DATASOURCE_URL="jdbc:postgresql://<unique-db-name>.postgres.database.azure.com:5432/portfolio?sslmode=require" `
    SPRING_DATASOURCE_USERNAME=<db-admin> SPRING_DATASOURCE_PASSWORD=secretref:db-password `
    ADMIN_EMAIL=<you@example.com> ADMIN_INITIAL_PASSWORD=secretref:admin-password REVALIDATE_SECRET=secretref:revalidate `
    FRONTEND_URL=https://<your-vercel-domain> CORS_ALLOWED_ORIGINS=https://<your-vercel-domain>
```

Notes:
- The JDBC URL **must** include `sslmode=require`; Azure PostgreSQL rejects unencrypted connections.
- The container filesystem is ephemeral, so set the three `CLOUDINARY_*` variables (otherwise uploaded photos and resumes disappear on restart).
- Keep one replica: login throttling and webhook de-duplication are in memory.
- `az containerapp create` prints the app's FQDN (`https://sreemanos-api.<hash>.centralindia.azurecontainerapps.io`). Use it as `BACKEND_URL` and `BACKEND_INTERNAL_URL` in Vercel (section 2), then check `<fqdn>/actuator/health` returns `{"status":"UP"}` before deploying the frontend.
- Container Apps terminates TLS and sends `X-Forwarded-*`, which the `prod` profile honours (Secure session cookie).
- Stop paying when idle: Flexible Server can be stopped from the portal; the Container App bills while a replica runs.

## 1b. Backend on Railway (alternative)

1. New project, add a **PostgreSQL** service, then a service from this repository with root directory `backend`.
2. Build: `./mvnw -B -DskipTests package` (needs JDK 21 or newer; on Railway set `NIXPACKS_JDK_VERSION=21`). Start: `java -jar target/portfolio-*.jar`.
3. Set variables (never commit them):

| Variable | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` (Secure cookies, forwarded headers) |
| `DB_HOST`, `DB_USER`, `DB_PASSWORD` (and optional `DB_PORT`=5432, `DB_NAME`=portfolio) | Azure PostgreSQL flexible server, read by the `prod` profile (TLS is forced with `sslmode=require`). `DB_PASSWORD` must be a secret |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | alternative for other hosts such as Railway (JDBC URL form, `jdbc:postgresql://host:port/db`); overrides the `DB_*` settings |
| `ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD` | the first admin; used only when no admin exists. Change it from Settings afterwards |
| `FRONTEND_URL` | the Vercel URL, e.g. `https://your-domain.com` |
| `CORS_ALLOWED_ORIGINS` | same origin as `FRONTEND_URL` |
| `REVALIDATE_SECRET` | long random string, identical to the frontend value |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | enables Cloudinary storage. Without all three, uploads go to local disk (`UPLOAD_DIR`), which is **lost on redeploy** on Railway unless a volume is mounted |
| `GITHUB_USERNAME`, `GITHUB_TOKEN` (optional) | enables the GitHub sync. The token never leaves the backend |
| `GITHUB_WEBHOOK_SECRET` (optional) | enables `POST /api/webhooks/github`. In the GitHub repository settings add a webhook to `https://<api-host>/api/webhooks/github`, content type `application/json`, the same secret, events: push and repository |
| `ANTHROPIC_API_KEY` (optional), `ANTHROPIC_MODEL` | enables "Import with AI draft" in the admin GitHub screen. Server-only |
| `SMTP_*`, `CONTACT_NOTIFY_TO` | optional contact-message email notifications |

## 2. Frontend (Vercel)

1. Import the repository, root directory `frontend`, framework Next.js.
2. Variables: `BACKEND_URL` and `BACKEND_INTERNAL_URL` (the Railway public URL), `REVALIDATE_SECRET` (same as the backend),
   `NEXT_PUBLIC_SITE_URL` (the public site URL, used for the sitemap and social cards).
3. Browser calls to `/api/*` are rewritten to the backend, so the admin session cookie stays first-party.

## 3. After the first deploy

- Sign in at `/admin/login`, change the password, fill in the profile, upload a resume and photo.
- Check `/sitemap.xml`, `/robots.txt` and a project page's social card (`/opengraph-image`).
- GitHub sync: set `GITHUB_USERNAME`, then GitHub > Sync now. New repositories always land in the review queue.