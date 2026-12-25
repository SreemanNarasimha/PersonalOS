"use client";

import { ChevronLeft, ChevronRight, X } from "lucide-react";
import Image from "next/image";
import { useCallback, useEffect, useRef, useState } from "react";
import type { ProjectImage } from "@/types/api";

/**
 * Screenshot gallery with an accessible lightbox built on the native <dialog>
 * element (focus trapping and Esc-to-close come from the browser).
 */
export function Gallery({ images, title }: { images: ProjectImage[]; title: string }) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [index, setIndex] = useState(0);

  const open = (i: number) => {
    setIndex(i);
    dialogRef.current?.showModal();
  };
  const close = () => dialogRef.current?.close();
  const step = useCallback(
    (delta: number) => setIndex((i) => (i + delta + images.length) % images.length),
    [images.length],
  );

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "ArrowRight") step(1);
      if (e.key === "ArrowLeft") step(-1);
    };
    dialog.addEventListener("keydown", onKey);
    return () => dialog.removeEventListener("keydown", onKey);
  }, [step]);

  if (images.length === 0) return null;
  const current = images[index]!;

  return (
    <>
      <ul className="grid gap-4 sm:grid-cols-2">
        {images.map((img, i) => (
          <li key={img.id} className={i === 0 && images.length % 2 === 1 ? "sm:col-span-2" : undefined}>
            <button
              type="button"
              onClick={() => open(i)}
              className="group relative block aspect-[16/10] w-full overflow-hidden rounded-[14px] border border-border bg-surface"
              aria-label={`Open screenshot ${i + 1} of ${images.length}${img.caption ? `: ${img.caption}` : ""}`}
            >
              <Image
                src={img.media.url}
                alt={img.media.altText ?? ""}
                fill
                sizes="(min-width: 1024px) 600px, 100vw"
                className="object-cover transition-transform duration-500 ease-out-soft group-hover:scale-[1.02]"
              />
            </button>
            {img.caption && <p className="mt-2 text-sm text-muted">{img.caption}</p>}
          </li>
        ))}
      </ul>

      <dialog
        ref={dialogRef}
        aria-label={`${title} screenshots`}
        onClick={(e) => e.target === dialogRef.current && close()}
        className="m-auto h-[min(90dvh,900px)] w-[min(94vw,1400px)] max-w-none bg-transparent p-0 text-white backdrop:bg-black/85 backdrop:backdrop-blur-sm"
      >
        <div className="relative flex h-full flex-col">
          <div className="relative flex-1">
            <Image
              src={current.media.url}
              alt={current.media.altText ?? ""}
              fill
              sizes="94vw"
              className="object-contain"
            />
          </div>
          <div className="flex items-center justify-between gap-4 pt-4 text-sm">
            <p className="text-white/80">
              {index + 1} / {images.length}
              {current.caption && <> · {current.caption}</>}
            </p>
            <div className="flex gap-2">
              {images.length > 1 && (
                <>
                  <button type="button" onClick={() => step(-1)} aria-label="Previous screenshot" className="rounded-full p-2 hover:bg-white/10">
                    <ChevronLeft className="size-5" aria-hidden />
                  </button>
                  <button type="button" onClick={() => step(1)} aria-label="Next screenshot" className="rounded-full p-2 hover:bg-white/10">
                    <ChevronRight className="size-5" aria-hidden />
                  </button>
                </>
              )}
              <button type="button" onClick={close} aria-label="Close" className="rounded-full p-2 hover:bg-white/10">
                <X className="size-5" aria-hidden />
              </button>
            </div>
          </div>
        </div>
      </dialog>
    </>
  );
}
