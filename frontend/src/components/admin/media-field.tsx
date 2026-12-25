"use client";

import { useMutation } from "@tanstack/react-query";
import { ImageIcon, Trash2, Upload } from "lucide-react";
import Image from "next/image";
import { useId, useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { errorMessage } from "@/lib/admin/forms";
import { type MediaPurpose, media as mediaApi } from "@/services/admin";
import type { Media } from "@/types/api";
import { useToast } from "./toast";
import { Input } from "./ui";

/**
 * Upload / replace / remove an image (or a PDF when `allowPdf`). The file is sent to the backend,
 * which checks its real type and size; the form keeps only the returned media id.
 */
export function MediaField({
  value,
  onChange,
  purpose,
  label,
  allowPdf = false,
}: {
  value: Media | null;
  onChange: (media: Media | null) => void;
  purpose: MediaPurpose;
  label: string;
  allowPdf?: boolean;
}) {
  const toast = useToast();
  const inputId = useId();
  const fileRef = useRef<HTMLInputElement>(null);
  const [alt, setAlt] = useState("");
  const [error, setError] = useState<string | null>(null);

  const upload = useMutation({
    mutationFn: (file: File) => mediaApi.upload(file, purpose, alt.trim() || file.name.replace(/\.[^.]+$/, "")),
    onSuccess: (m) => {
      setError(null);
      onChange(m);
      toast.success(`${label} uploaded`);
    },
    onError: (e) => setError(errorMessage(e)),
  });

  const accept = allowPdf ? "image/jpeg,image/png,image/webp,application/pdf" : "image/jpeg,image/png,image/webp";
  const isPdf = value?.resourceType === "RAW";

  return (
    <div className="space-y-2">
      <div className="flex items-start gap-3">
        <div className="relative flex size-20 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-border bg-surface">
          {value && !isPdf ? (
            <Image src={value.url} alt={value.altText ?? ""} fill sizes="80px" className="object-cover" unoptimized />
          ) : (
            <ImageIcon className="size-6 text-muted" aria-hidden />
          )}
        </div>
        <div className="min-w-0 flex-1 space-y-2">
          <Input
            aria-label={`${label} description (alt text)`}
            placeholder="Describe the image for screen readers"
            value={value && !upload.isPending ? (value.altText ?? "") : alt}
            readOnly={!!value}
            onChange={(e) => setAlt(e.target.value)}
          />
          <div className="flex flex-wrap gap-2">
            <input
              id={inputId}
              ref={fileRef}
              type="file"
              accept={accept}
              className="sr-only"
              onChange={(e) => {
                const f = e.target.files?.[0];
                e.target.value = "";
                if (f) upload.mutate(f);
              }}
            />
            <Button type="button" variant="outline" size="sm" disabled={upload.isPending} onClick={() => fileRef.current?.click()}>
              <Upload className="size-4" aria-hidden /> {upload.isPending ? "Uploading…" : value ? "Replace" : "Upload"}
            </Button>
            {value && (
              <Button type="button" variant="outline" size="sm" onClick={() => onChange(null)}>
                <Trash2 className="size-4" aria-hidden /> Remove
              </Button>
            )}
          </div>
        </div>
      </div>
      {isPdf && value && (
        <a href={value.url} target="_blank" rel="noreferrer" className="text-sm text-accent-strong underline">
          View uploaded PDF
        </a>
      )}
      <p className="text-xs text-muted">
        {allowPdf ? "JPEG, PNG, WebP (max 5 MB) or PDF (max 10 MB)." : "JPEG, PNG or WebP, max 5 MB."} Add the description before choosing a file.
      </p>
      {error && (
        <p role="alert" className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}