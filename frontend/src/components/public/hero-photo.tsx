"use client";

import { motion, useReducedMotion } from "motion/react";
import Image from "next/image";
import type { Media } from "@/types/api";

/** Taped ID card for the hero: portrait on top, details below. Falls back to initials until a photo is uploaded. */
export function HeroPhoto({ name, photo, rows }: { name: string; photo: Media | null; rows: { label: string; value: string }[] }) {
  const reduce = useReducedMotion();
  const initials = name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]!.toUpperCase())
    .join("");

  return (
    <motion.aside
      aria-label="Profile card"
      initial={reduce ? { opacity: 0 } : { opacity: 0, y: 30, rotate: -6 }}
      animate={{ opacity: 1, y: 0, rotate: 2.2 }}
      whileHover={reduce ? undefined : { rotate: 0, y: -4 }}
      transition={{ duration: 0.8, ease: [0.22, 1, 0.36, 1], delay: 0.2 }}
      className="relative mx-auto w-full max-w-xs border border-[#cfc7b0] bg-[#fffdf5] p-5 shadow-[0_10px_24px_rgb(0_0_0/0.12)] lg:max-w-none"
    >
      <span aria-hidden className="absolute -top-3 left-1/2 h-6 w-24 -translate-x-1/2 -rotate-3 bg-[var(--tape)]" />
      <div className="animate-float">
        <div className="relative aspect-[4/5] overflow-hidden border border-[#c9bf9f] bg-surface">
          {photo ? (
            <Image src={photo.url} alt={photo.altText ?? name} fill priority sizes="(min-width: 1024px) 340px, 288px" className="object-cover" />
          ) : (
            <div aria-hidden className="relative flex size-full items-center justify-center [background:repeating-linear-gradient(45deg,transparent_0_14px,rgb(29_58_122/0.12)_14px_15px)]">
              <span className="font-display text-8xl font-bold text-foreground/70">{initials}</span>
              <span className="absolute bottom-2 left-3 font-mono text-[10px] uppercase tracking-[0.08em]">add a photo in settings</span>
            </div>
          )}
        </div>
        <h3 className="mt-4">{name.split(/\s+/)[0]}</h3>
        <dl className="mt-3 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1.5 font-mono text-[0.78rem]">
          {rows.map((r) => (
            <div key={r.label} className="contents">
              <dt className="uppercase tracking-[0.08em] text-muted">{r.label}</dt>
              <dd className="text-[#4a4a48]">{r.value}</dd>
            </div>
          ))}
        </dl>
      </div>
    </motion.aside>
  );
}