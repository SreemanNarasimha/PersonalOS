# Starts the local backend (embedded PostgreSQL) wired to the local frontend, so that admin edits refresh the public site.
# Usage, from anywhere:  .\scripts\dev-backend.ps1 -GithubUsername your-github-name
# Optional: -GithubToken (read-only, public repos) raises the GitHub rate limit.
param([string]$GithubUsername = $env:GITHUB_USERNAME, [string]$GithubToken = $env:GITHUB_TOKEN)
if ($GithubUsername) { $env:GITHUB_USERNAME = $GithubUsername }
if ($GithubToken) { $env:GITHUB_TOKEN = $GithubToken }
$root = Split-Path $PSScriptRoot -Parent
$line = Select-String -Path "$root\frontend\.env.local" -Pattern '^REVALIDATE_SECRET=' | Select-Object -First 1
if (-not $line) { Write-Error "REVALIDATE_SECRET is missing from frontend\.env.local"; exit 1 }
$env:REVALIDATE_SECRET = ($line.Line -split '=', 2)[1].Trim()
$env:FRONTEND_URL = "http://localhost:3000"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:3000"
Set-Location "$root\backend"
.\mvnw.cmd spring-boot:test-run