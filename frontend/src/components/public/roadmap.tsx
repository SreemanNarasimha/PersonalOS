"use client";

import { motion, useReducedMotion, useScroll, useSpring } from "motion/react";
import { useRef } from "react";

const ease = [0.22, 1, 0.36, 1] as const;

/** Vertical spine that draws itself as you scroll past. */
export function RoadmapFrame({ children }: { children: React.ReactNode }) {
  const ref = useRef<HTMLOListElement>(null);
  const reduce = useReducedMotion();
  const { scrollYProgress } = useScroll({ target: ref, offset: ["start 75%", "end 55%"] });
  const grow = useSpring(scrollYProgress, { stiffness: 90, damping: 24, mass: 0.4 });

  return (
    <ol ref={ref} className="relative">
      <span aria-hidden className="absolute bottom-0 left-[11px] top-2 w-0.5 rounded bg-border md:left-1/2 md:-translate-x-1/2" />
      <motion.span
        aria-hidden
        style={{ scaleY: reduce ? 1 : grow }}
        className="absolute bottom-0 left-[11px] top-2 w-0.5 origin-top rounded bg-gradient-to-b from-accent via-accent to-accent/30 md:left-1/2 md:-translate-x-1/2"
      />
      {children}
    </ol>
  );
}

/** A stop on the road: pops in, and pulses when it is the current role. */
export function RoadmapNode({ current }: { current: boolean }) {
  return (
    <motion.span
      aria-hidden
      initial={{ scale: 0 }}
      whileInView={{ scale: 1 }}
      viewport={{ once: true, margin: "0px 0px -80px 0px" }}
      transition={{ type: "spring", stiffness: 300, damping: 16 }}
      className="absolute left-0 top-1.5 z-10 flex size-6 items-center justify-center rounded-full border-2 border-accent bg-background md:left-1/2 md:-ml-3"
    >
      {current && <span className="absolute inline-flex size-full animate-ping rounded-full bg-accent/50 motion-reduce:hidden" />}
      <span className={`size-2.5 rounded-full ${current ? "bg-accent" : "bg-accent/60"}`} />
    </motion.span>
  );
}

/** Card that slides in from its own side of the road. */
export function RoadmapCard({ children, side, className }: { children: React.ReactNode; side: "left" | "right"; className?: string }) {
  const reduce = useReducedMotion();
  const x = reduce ? 0 : side === "left" ? -48 : 48;
  return (
    <motion.div
      initial={{ opacity: 0, x }}
      whileInView={{ opacity: 1, x: 0 }}
      viewport={{ once: true, margin: "0px 0px -60px 0px" }}
      transition={{ duration: 0.6, ease }}
      whileHover={reduce ? undefined : { y: -3 }}
      className={className}
    >
      {children}
    </motion.div>
  );
}