#!/usr/bin/env node
/**
 * Seeds a LOCAL backend with the owner's confirmed facts plus clearly marked
 * placeholders, through the admin API (the same path the dashboard will use).
 * It replaces the Phase 2 frontend mocks.
 *
 * Usage (PowerShell), with the backend running (`backend> .\mvnw.cmd spring-boot:test-run`):
 *   $env:SEED_ADMIN_EMAIL = "admin@localhost.test"
 *   $env:SEED_ADMIN_PASSWORD = "<password printed by the backend on first start>"
 *   node scripts/seed-local.mjs
 *
 * Options: SEED_API_URL (default http://localhost:8080). Refuses to run when the
 * database already has projects, and refuses any non-local URL.
 *
 * CONTENT POLICY: only CONFIRMED facts are stated as facts. Everything marked
 * PLACEHOLDER must be replaced by the owner in the dashboard.
 */

const api = (process.env.SEED_API_URL ?? "http://localhost:8080").replace(/\/$/, "");
const email = process.env.SEED_ADMIN_EMAIL;
const password = process.env.SEED_ADMIN_PASSWORD;

if (!/^https?:\/\/(localhost|127\.0\.0\.1|\[::1\])(:\d+)?$/.test(api)) {
  fail(`Refusing to seed ${api}: this script is for a local backend only.`);
}
if (!email || !password) fail("Set SEED_ADMIN_EMAIL and SEED_ADMIN_PASSWORD.");

const cookies = new Map();

async function call(method, path, body) {
  const headers = { Accept: "application/json" };
  if (cookies.size) headers.Cookie = [...cookies].map(([k, v]) => `${k}=${v}`).join("; ");
  if (cookies.has("XSRF-TOKEN")) headers["X-XSRF-TOKEN"] = cookies.get("XSRF-TOKEN");
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const res = await fetch(`${api}${path}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  for (const c of res.headers.getSetCookie()) {
    const [pair] = c.split(";");
    const i = pair.indexOf("=");
    const name = pair.slice(0, i);
    const value = pair.slice(i + 1);
    if (value) cookies.set(name, value);
    else cookies.delete(name);
  }
  const text = await res.text();
  const json = text ? JSON.parse(text) : null;
  if (!res.ok) fail(`${method} ${path} → ${res.status}\n${text}`);
  return json;
}

function fail(message) {
  console.error(message);
  process.exit(1);
}

async function publish(resource, id) {
  await call("PATCH", `/api/admin/${resource}/${id}/publish`);
}

// ===== Run =====
await call("GET", "/api/auth/csrf");
await call("POST", "/api/auth/login", { email, password });

const existing = await call("GET", "/api/admin/projects?size=1");
if (existing.totalItems > 0) fail("The database already has projects; not seeding twice. Delete backend/.local to start over.");

await call("PUT", "/api/admin/profile", {
  fullName: "Sreeman Narasimha", // CONFIRMED
  headline: "Software developer working with Java, Spring Boot and React.", // PLACEHOLDER: confirm wording
  // CONFIRMED facts (education + internship); wording is a placeholder
  shortBio:
    "B.Tech Electronics and Communication Engineering student (2022–2026) and Software Development Intern at KodNest Technologies.",
  aboutMarkdown: [
    "I'm a B.Tech Electronics and Communication Engineering student at Audisankara Institute of Technology (2022–2026), currently working as a Software Development Intern at KodNest Technologies.",
    "",
    "_Placeholder: replace this with your own story — what you build, what you're learning, and what kind of role you're looking for._",
  ].join("\n"),
  location: null,
  publicEmail: null,
  photoMediaId: null,
  socialLinks: [], // PLACEHOLDER: add GitHub / LinkedIn URLs
  openToWork: false, // PLACEHOLDER
  seoTitle: null,
  seoDescription: null,
});

const projects = [
  {
    title: "Lumora", // CONFIRMED
    summary: "E-commerce application.", // CONFIRMED (one line)
    category: "FULL_STACK", // PLACEHOLDER: to confirm
    technologies: ["Java", "Spring Boot", "React", "MySQL", "JWT"], // PLACEHOLDER: to confirm
    bodyMarkdown: [
      "## Overview",
      "_Placeholder: describe the problem Lumora solves and who it is for._",
      "",
      "## Key features",
      "_Placeholder: list the features that actually exist in the project._",
      "",
      "## Technical highlights",
      "_Placeholder: architecture, authentication, database design, deployment._",
    ].join("\n"),
    featured: true,
  },
  { title: "Asset Management System", summary: "Placeholder: one-line summary of the Asset Management System.", featured: true },
  { title: "HRMS", summary: "Placeholder: one-line summary of the HRMS project." },
  { title: "SSE Project", summary: "Placeholder: what the SSE project is." }, // CONFIRMED name only
];
for (const p of projects) {
  const created = await call("POST", "/api/admin/projects", {
    title: p.title,
    summary: p.summary,
    category: p.category ?? "OTHER",
    technologies: p.technologies ?? [],
    bodyMarkdown: p.bodyMarkdown ?? "_Placeholder: project write-up._",
  });
  if (p.featured) await call("PATCH", `/api/admin/projects/${created.id}/featured`, { featured: true });
  await publish("projects", created.id);
}

// PLACEHOLDER: inferred from the planning document; no proficiency levels set.
const skills = [
  ["Java", "LANGUAGE"], ["SQL", "LANGUAGE"],
  ["Spring Boot", "BACKEND"], ["REST APIs", "BACKEND"], ["JWT", "BACKEND"],
  ["React", "FRONTEND"], ["MySQL", "DATABASE"], ["Selenium", "TESTING"],
];
for (const [name, category] of skills) await call("POST", "/api/admin/skills", { name, category, visible: true });

const internship = await call("POST", "/api/admin/experience", {
  company: "KodNest Technologies", // CONFIRMED
  roleTitle: "Software Development Intern", // CONFIRMED
  employmentType: "INTERNSHIP", // CONFIRMED
  startDate: "2026-01-01", // PLACEHOLDER: real start date needed
  endDate: null,
  descriptionMarkdown: "- _Placeholder: 3–5 factual bullet points about your work._",
  technologies: [],
});
await publish("experience", internship.id);

const degree = await call("POST", "/api/admin/education", {
  institution: "Audisankara Institute of Technology", // CONFIRMED
  degree: "B.Tech", // CONFIRMED
  fieldOfStudy: "Electronics and Communication Engineering", // CONFIRMED
  startYear: 2022, // CONFIRMED
  endYear: 2026, // CONFIRMED
});
await publish("education", degree.id);

// Left as a DRAFT: no achievements are confirmed. Publish it locally only to preview the layout.
await call("POST", "/api/admin/achievements", {
  title: "Example certification (placeholder)",
  type: "CERTIFICATION",
  issuer: "Issuer name",
  issuedOn: "2026-01-01",
  description: "Placeholder entry to preview the layout. Replace with a real achievement or delete it.",
});

await call("POST", "/api/auth/logout");
console.log(`Seeded ${api}: profile, ${projects.length} projects, ${skills.length} skills, 1 experience, 1 education (published), 1 draft achievement.`);
