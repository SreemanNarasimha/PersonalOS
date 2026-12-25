# SreemanOS — UI Design

> Status: **Draft for approval** · Phase 1 · Last updated 2026-12-17
> Implements decisions D1 and D2 from `PROJECT_REQUIREMENTS.md`.

## 1. Design direction

**Public site: "quiet confidence."** A black-and-white editorial layout where the work does the talking. Generous whitespace, large type, one warm gold accent used sparingly (links, focus rings, active states, one highlight per screen). Motion is subtle and purposeful: content eases in as it enters the viewport and cards lift on hover. No particle backgrounds, no typewriter effects, no skill-percentage bars.

**Admin: "calm tool."** A dark sidebar with a light content area, dense but readable tables, clear status badges, and forms that save predictably. Speed and clarity matter more than decoration.

## 2. Design tokens

Defined once as CSS variables in `globals.css` and mapped into Tailwind and shadcn/ui.

### 2.1 Colour

| Token | Light | Dark | Use |
|---|---|---|---|
| `--background` | `#FFFFFF` | `#0A0A0A` | Page |
| `--surface` | `#F7F7F5` | `#141414` | Cards, sections |
| `--foreground` | `#0A0A0A` | `#F5F5F4` | Body text |
| `--muted` | `#6B6B6B` | `#A3A3A3` | Secondary text (meets 4.5:1 on background) |
| `--border` | `#E7E5E4` | `#262626` | Dividers, card outlines |
| `--accent` | `#B8892D` | `#D4A84B` | Gold: links, focus, highlights |
| `--accent-foreground` | `#0A0A0A` | `#0A0A0A` | Text on gold |
| `--success` | `#15803D` | `#22C55E` | Published badge |
| `--warning` | `#B45309` | `#F59E0B` | Draft badge |
| `--danger` | `#B91C1C` | `#EF4444` | Destructive actions |

The public site defaults to the visitor's system theme with a toggle. The admin defaults to light content with a `#0A0A0A` sidebar.

Gold text on white is used only at ≥ 18 px or as an underline/border; smaller gold-on-white text fails contrast.

### 2.2 Typography

| Role | Font | Size (desktop / mobile) | Weight |
|---|---|---|---|
| Display (hero name) | Inter Tight (or Geist) | 72 / 44 px, tracking −0.03em | 600 |
| H1 | same | 48 / 34 | 600 |
| H2 | same | 32 / 26 | 600 |
| H3 | same | 22 / 20 | 600 |
| Body | Inter (or Geist) | 17 / 16, line-height 1.65 | 400 |
| Small / meta | same | 14 | 500 |
| Mono (tech tags, code) | JetBrains Mono (or Geist Mono) | 13 | 500 |

Load via `next/font` (self-hosted, no layout shift). Body text measure is limited to about 68 characters.

### 2.3 Spacing, radius, elevation

- 4 px base scale; section padding 96 px desktop and 64 px mobile; content max-width 1200 px (text 720 px).
- Radius: 8 px for inputs and buttons, 14 px for cards, full for tags.
- Shadows only on hover/raised states: `0 8px 30px rgba(0,0,0,.06)`. In dark mode, raised elements use a lighter surface and border instead of a shadow.

### 2.4 Motion (Framer Motion)

| Pattern | Spec |
|---|---|
| Section reveal | opacity 0→1, y 16→0, 500 ms, ease `[0.22, 1, 0.36, 1]`, once, stagger children 60 ms |
| Card hover | y −4 px, shadow in, image scale 1.03, 200 ms |
| Page transition | fade 150 ms (no slide) |
| Nav | header becomes blurred/translucent after scrolling 24 px |
| Reduced motion | All of the above disabled with `useReducedMotion`; only opacity fades remain |

## 3. Public site

### 3.1 Global layout

- **Header:** wordmark "Sreeman" on the left; About · Projects · Experience · Skills · Achievements · Contact; a theme toggle; a "Resume" button (outlined, gold on hover). On mobile, a full-screen sheet menu.
- **Footer:** short line, social icons, "© 2026", last-updated date.

### 3.2 Pages

| Page | Layout |
|---|---|
| **Home** | Hero: small eyebrow ("Software Developer · open to work" only if `openToWork`), display-size name, one-line headline, two CTAs (View projects · Download resume), social row. Then **Featured projects** (2-up large cards on desktop), **What I work with** (compact skill chips by category), **Experience** (latest 2 entries, timeline style), **Contact** band (black, gold CTA) |
| **About** | Two columns: portrait (4:5, grayscale with colour on hover) and Markdown bio; quick facts list (location, education, current role) |
| **Projects** | Title + intro; filter chips (category, technology) as a URL query so filters are shareable; 3-up grid → 2 → 1. Card: thumbnail 16:10, title, summary (2 lines), up to 4 mono tech tags (+N), GitHub/live icons |
| **Project detail** | Hero (title, summary, links, tech tags, role and dates), wide gallery (click → lightbox), Markdown body with styled headings and code blocks, GitHub stats strip (stars, forks, languages bar) when linked, "Next project" footer link |
| **Experience** | Vertical timeline: left rail with dates, right card with role, company, type badge, Markdown bullets, tech tags |
| **Skills** | Grouped grid by category; each skill is a chip with an optional icon. Proficiency is shown as a word label only if set (no percentages) |
| **Achievements** | Filter by type; cards with issuer, date, "View credential" link and a certificate thumbnail that opens a lightbox (PDFs open in a new tab) |
| **Education** | Simple cards: degree, field, institution, years, grade if provided |
| **Contact** | Short intro and email; form (name, email, subject, message) with inline Zod validation, a hidden honeypot field, a submit state, and success/error toasts |
| **404** | Large "404", one-line message, link home |

### 3.3 Components (public)

`SiteHeader`, `MobileNav`, `ThemeToggle`, `Hero`, `SectionHeading`, `ProjectCard`, `ProjectGrid`, `FilterChips`, `TechTag`, `Gallery` + `Lightbox`, `MarkdownContent`, `GithubStats`, `Timeline` + `TimelineItem`, `SkillChip`, `AchievementCard`, `EducationCard`, `ContactForm`, `ResumeButton`, `Reveal` (motion wrapper), `SiteFooter`.

## 4. Admin dashboard

### 4.1 Shell

```
┌────────────┬──────────────────────────────────────────────┐
│ SreemanOS  │  Projects                      [+ New project]│
│            │  ─────────────────────────────────────────────│
│ ▸ Overview │  [Search…]  [Status ▾]                        │
│ ▸ Projects │  ┌──────────────────────────────────────────┐ │
│ ▸ GitHub ③ │  │ ▢ Title      Category  Status   Updated  │ │
│ ▸ Skills   │  │ ⋮ Lumora     Full stack ●Published 2d    │ │
│ ▸ Achieve. │  │ ⋮ HRMS       Full stack ●Draft     5d    │ │
│ ▸ Experien.│  └──────────────────────────────────────────┘ │
│ ▸ Education│                                               │
│ ▸ Resume   │                                               │
│ ▸ Messages②│                                               │
│ ▸ Settings │                                               │
│ ─────────  │                                               │
│ View site ↗│                                               │
│ Log out    │                                               │
└────────────┴──────────────────────────────────────────────┘
```

- Sidebar 248 px, `#0A0A0A`, white text, gold left border on the active item, count badges for repos awaiting review and unread messages. It collapses to icons below 1024 px and becomes a sheet on mobile.
- The top of each page has a title, a primary action, and breadcrumbs on edit screens.

### 4.2 Screens

| Screen | Content |
|---|---|
| **Login** | Centred card on a black background: wordmark, email, password, submit; generic error text; no "sign up" link |
| **Overview** | Greeting, four stat cards (projects by status, achievements, unread messages, repos to review), last sync card with a "Sync now" button (V2), recent activity list, quick actions |
| **List screens** | shadcn `DataTable`: search, status filter, sortable columns, row actions menu (Edit, Publish/Unpublish, Archive, Delete), up/down buttons for reordering (only where order affects the site), empty state with a CTA |
| **Project editor** | Two-column form. Left: title, slug (auto, lock icon once published), summary with a character counter, Markdown body with an Edit/Preview tab, category, technologies (combobox with create), role, dates, URLs. Right panel: status badge, Publish / Save draft buttons, featured toggle, thumbnail uploader, screenshots uploader (drag to reorder, caption and alt text per image), SEO fields (collapsible), "View on site" link when published |
| **Other editors** | The same pattern, shown in a side sheet for small entities (skills) and as a full page for larger ones |
| **Resume** | Upload dropzone (PDF), versions table (label, uploaded date, active badge, set active, download, delete) |
| **Messages** | Inbox list (unread in bold) and a reading pane; mark read, archive, delete; "Reply by email" opens `mailto:` |
| **GitHub (V2)** | Tabs: To review · Imported · Ignored · Sync history. Repo rows show name, language dot, topics, stars, pushed date, with Import / Ignore actions. A README preview drawer |
| **Settings** | Profile form, social links repeater, SEO defaults, change password |

### 4.3 Interaction rules

- **Save behaviour:** explicit Save buttons. A "Saved" toast appears on success. Leaving with unsaved changes shows a confirm prompt.
- **Destructive actions:** a confirm dialog that names the item ("Delete project 'HRMS'? This cannot be undone.").
- **Status badges:** Published (green dot), Draft (amber), Archived (grey).
- **Errors:** field errors from Problem Details are mapped onto form fields; any other error shows a toast with `detail`.
- **Loading:** skeletons for tables and cards; buttons show a spinner and are disabled while submitting.

## 5. Accessibility checklist

- Every interactive element is reachable by keyboard, with a visible 2 px gold focus ring offset 2 px.
- Image uploads require alt text; decorative images use `alt=""`.
- Colour is never the only signal: badges carry text, form errors carry a message.
- Landmarks (`header`, `nav`, `main`, `footer`), one `h1` per page, logical heading order.
- Lightbox and dialogs trap focus and close on Esc (native <dialog>).

## 6. Assets needed from the owner

- A professional portrait (≥ 1200 px on the short side).
- Project screenshots (16:10 recommended, ≥ 1600 px wide) for each project.
- Optional: company and college logos (SVG or PNG with transparency).
- Optional: a favicon and monogram preference (the default is an "S" monogram in gold on black).
