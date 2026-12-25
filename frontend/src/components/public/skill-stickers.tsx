"use client";

import { motion, useReducedMotion } from "motion/react";
import Image from "next/image";
import type { SkillIconData } from "@/lib/skill-icons";

export interface StickerSkill {
  id: number;
  name: string;
  level?: string | null;
  icon: SkillIconData | null;
  /** Uploaded icon (takes priority over the brand mark). */
  imageUrl?: string | null;
}

const TILTS = [-2.2, 1.4, -0.8, 2, -1.6, 0.9];

/**
 * Skills as paper stickers stuck on a notebook page: ink-blue line icons that turn to the brand colour
 * on hover, handwritten labels, a small tilt each, and a pop-in as they scroll into view.
 */
export function SkillStickers({ skills, centered = false }: { skills: StickerSkill[]; centered?: boolean }) {
  const reduce = useReducedMotion();
  return (
    <ul className={`flex flex-wrap gap-x-4 gap-y-6 ${centered ? "justify-center" : ""}`}>
      {skills.map((s, i) => {
        const tilt = TILTS[i % TILTS.length];
        return (
          <motion.li
            key={s.id}
            initial={reduce ? { opacity: 0 } : { opacity: 0, scale: 0.6, rotate: tilt * 4, y: 14 }}
            whileInView={{ opacity: 1, scale: 1, rotate: reduce ? 0 : tilt, y: 0 }}
            viewport={{ once: true, margin: "0px 0px -30px 0px" }}
            transition={{ type: "spring", stiffness: 260, damping: 16, delay: Math.min(i * 0.035, 0.5) }}
            whileHover={reduce ? undefined : { rotate: 0, y: -5, scale: 1.06 }}
            className="group relative"
            style={{ ["--brand" as string]: s.icon?.color ?? "var(--accent)" }}
          >
            {i % 3 === 0 && (
              <span aria-hidden className="absolute -top-2 left-1/2 z-10 h-4 w-12 -translate-x-1/2 -rotate-3 bg-[rgba(230,210,140,.8)]" />
            )}
            <div className="flex min-w-[6.5rem] flex-col items-center gap-1.5 border-2 border-foreground bg-surface-raised px-4 pb-3 pt-4 text-center shadow-[3px_3px_0_rgba(29,58,122,.22)] transition-shadow group-hover:shadow-[5px_5px_0_rgba(29,58,122,.3)]">
              <span className="flex size-11 items-center justify-center">
                {s.imageUrl ? (
                  <Image src={s.imageUrl} alt="" width={36} height={36} className="size-9 object-contain" />
                ) : s.icon ? (
                  <svg
                    viewBox="0 0 24 24"
                    aria-hidden
                    className="size-8 fill-foreground transition-[fill,transform] duration-300 group-hover:scale-110 group-hover:fill-[var(--brand)]"
                  >
                    <path d={s.icon.path} />
                  </svg>
                ) : (
                  <span aria-hidden className="hand text-4xl font-bold text-accent">
                    {s.name[0]?.toUpperCase()}
                  </span>
                )}
              </span>
              <span className="hand text-2xl font-bold leading-none text-foreground">{s.name}</span>
              {s.level && <span className="nb-link text-xs text-muted">{s.level}</span>}
            </div>
          </motion.li>
        );
      })}
    </ul>
  );
}