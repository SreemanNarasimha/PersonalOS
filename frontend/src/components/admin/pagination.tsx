"use client";

import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";

export function Pagination({
  page,
  totalPages,
  totalItems,
  onPage,
  label = ["item", "items"],
}: {
  page: number;
  totalPages: number;
  totalItems: number;
  onPage: (page: number) => void;
  /** Singular and plural noun, e.g. ["message", "messages"]. */
  label?: [string, string];
}) {
  const count = `${totalItems} ${totalItems === 1 ? label[0] : label[1]}`;
  if (totalPages <= 1) return <p className="mt-4 text-sm text-muted">{count}</p>;
  return (
    <nav aria-label="Pagination" className="mt-4 flex items-center justify-between gap-4 text-sm">
      <p className="text-muted">
        Page {page + 1} of {totalPages} · {count}
      </p>
      <div className="flex gap-2">
        <Button variant="outline" size="sm" disabled={page === 0} onClick={() => onPage(page - 1)}>
          <ChevronLeft className="size-4" aria-hidden /> Previous
        </Button>
        <Button variant="outline" size="sm" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>
          Next <ChevronRight className="size-4" aria-hidden />
        </Button>
      </div>
    </nav>
  );
}
