import * as simple from "simple-icons";

export interface SkillIconData {
  path: string;
  /** Brand colour, or null when it would be unreadable on a dark or light page (then currentColor is used). */
  color: string | null;
}

interface SimpleIcon {
  title: string;
  slug: string;
  hex: string;
  path: string;
}

const norm = (s: string) => s.toLowerCase().replace(/\+/g, "plus").replace(/[^a-z0-9]/g, "");

let index: Map<string, SimpleIcon> | null = null;
function icons() {
  if (!index) {
    index = new Map();
    for (const v of Object.values(simple) as unknown[]) {
      const i = v as Partial<SimpleIcon>;
      if (i && typeof i === "object" && i.title && i.path && i.slug && i.hex) {
        index.set(norm(i.title), i as SimpleIcon);
        index.set(norm(i.slug), i as SimpleIcon);
      }
    }
  }
  return index;
}

// Names people type that differ from the brand title. Java has no mark in simple-icons (Oracle trademark),
// so it maps to the OpenJDK logo.
const ALIASES: Record<string, string> = {
  java: "openjdk",
  css3: "css",
  html: "html5",
  js: "javascript",
  ts: "typescript",
  reactjs: "react",
  nodejs: "nodedotjs",
  node: "nodedotjs",
  nextjs: "nextdotjs",
  maven: "apachemaven",
  vscode: "visualstudiocode",
  postgres: "postgresql",
  tailwind: "tailwindcss",
  restapi: "openapiinitiative",
  restapis: "openapiinitiative",
  jpa: "hibernate",
  junit: "junit5",
  aws: "amazonwebservices",
  k8s: "kubernetes",
  jwt: "jsonwebtokens",
};

function luminance(hex: string) {
  const [r, g, b] = [0, 2, 4].map((i) => {
    const c = parseInt(hex.slice(i, i + 2), 16) / 255;
    return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

export function resolveSkillIcon(name: string, iconKey: string | null): SkillIconData | null {
  const map = icons();
  const candidates = [iconKey, name].filter(Boolean).map((s) => norm(s!));
  for (const c of candidates) {
    const hit = map.get(c) ?? map.get(ALIASES[c] ?? "");
    if (hit) {
      const lum = luminance(hit.hex);
      return { path: hit.path, color: lum < 0.12 || lum > 0.85 ? null : `#${hit.hex}` };
    }
  }
  return null;
}