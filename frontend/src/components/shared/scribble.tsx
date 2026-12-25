"use client";

import { motion, useReducedMotion } from "motion/react";

/** A red-pen stroke that writes itself in when it scrolls into view. */
function Stroke({ viewBox, paths, className, stretch = false }: { viewBox: string; paths: string[]; className?: string; stretch?: boolean }) {
  const reduce = useReducedMotion();
  return (
    <svg viewBox={viewBox} preserveAspectRatio={stretch ? "none" : undefined} aria-hidden className={className} fill="none">
      {paths.map((d, i) => (
        <motion.path
          key={d}
          d={d}
          stroke="var(--accent)"
          strokeWidth={2.6}
          strokeLinecap="round"
          strokeLinejoin="round"
          vectorEffect="non-scaling-stroke"
          initial={{ pathLength: reduce ? 1 : 0 }}
          whileInView={{ pathLength: 1 }}
          viewport={{ once: true, amount: 0.6 }}
          transition={{ duration: 1.5, delay: 0.2 + i * 0.5, ease: [0.6, 0, 0.3, 1] }}
        />
      ))}
    </svg>
  );
}

/** Hand-drawn ring round a word (place inside a `relative inline-block` span). */
export function ScribbleCircle() {
  return (
    <Stroke
      stretch
      viewBox="0 0 300 120"
      paths={["M20 62 C 30 8, 270 6, 282 58 C 292 108, 40 118, 16 64 C 12 40, 60 14, 150 14"]}
      className="pointer-events-none absolute -left-[8%] -top-[14%] h-[130%] w-[116%] overflow-visible"
    />
  );
}

/** Curved arrow pointing at the section content. */
export function ScribbleArrow({ className = "" }: { className?: string }) {
  return <Stroke viewBox="0 0 120 60" paths={["M6 40 C 40 10, 80 12, 110 30", "M96 22 L110 30 L98 40"]} className={`hidden h-12 w-24 shrink-0 sm:block ${className}`} />;
}

export function ScribbleUnderline({ className = "" }: { className?: string }) {
  return <Stroke stretch viewBox="0 0 300 14" paths={["M2 9 C 60 2, 120 14, 180 6 S 280 4, 298 9"]} className={`mt-1 h-3 w-48 md:w-72 ${className}`} />;
}