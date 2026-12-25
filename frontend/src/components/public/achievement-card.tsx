import { ArrowUpRight, Award, FileText } from "lucide-react";
import Image from "next/image";
import { achievementTypeLabel } from "@/lib/labels";
import { formatDate } from "@/lib/utils";
import type { Achievement } from "@/types/api";

export function AchievementCard({ item }: { item: Achievement }) {
  const cert = item.certificate;
  const certIsImage = cert?.resourceType === "IMAGE";

  return (
    <article className="flex h-full flex-col overflow-hidden rounded-[14px] border border-border bg-surface-raised">
      {cert && certIsImage ? (
        <a href={cert.url} target="_blank" rel="noopener noreferrer" className="group relative block aspect-[4/3] bg-surface">
          <Image
            src={cert.url}
            alt={cert.altText ?? `${item.title} certificate`}
            fill
            sizes="(min-width: 1024px) 380px, (min-width: 640px) 50vw, 100vw"
            className="object-contain p-4 transition-transform duration-500 group-hover:scale-[1.02]"
          />
        </a>
      ) : (
        <div aria-hidden className="flex aspect-[4/3] items-center justify-center bg-surface text-muted">
          <Award className="size-10 stroke-[1.25]" />
        </div>
      )}
      <div className="flex flex-1 flex-col gap-2 p-5">
        <p className="font-mono text-[0.7rem] uppercase tracking-[0.16em] text-accent-strong">
          {achievementTypeLabel[item.type]}
        </p>
        <h3 className="text-lg leading-snug">{item.title}</h3>
        <p className="text-sm text-muted">
          {item.issuer} · <time dateTime={item.issuedOn}>{formatDate(item.issuedOn)}</time>
          {item.expiresOn && <> · expires {formatDate(item.expiresOn)}</>}
        </p>
        {item.description && <p className="text-[0.95rem] text-muted">{item.description}</p>}
        <div className="mt-auto flex flex-wrap gap-4 pt-2 text-sm font-medium">
          {item.credentialUrl && (
            <a
              href={item.credentialUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-foreground hover:text-accent-strong"
            >
              View credential <ArrowUpRight className="size-4" aria-hidden />
            </a>
          )}
          {cert && !certIsImage && (
            <a
              href={cert.url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-foreground hover:text-accent-strong"
            >
              <FileText className="size-4" aria-hidden /> Certificate (PDF)
            </a>
          )}
        </div>
      </div>
    </article>
  );
}
