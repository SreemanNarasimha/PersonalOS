"use client";

import { useState } from "react";
import { RevealGroup, RevealItem } from "@/components/shared/reveal";
import { achievementTypeLabel } from "@/lib/labels";
import type { Achievement, AchievementType } from "@/types/api";
import { AchievementCard } from "./achievement-card";
import { FilterChips } from "./filter-chips";

export function AchievementList({ items }: { items: Achievement[] }) {
  const [type, setType] = useState<string | null>(null);
  const types = [...new Set(items.map((a) => a.type))] as AchievementType[];
  const shown = type ? items.filter((a) => a.type === type) : items;

  return (
    <div className="space-y-10">
      {types.length > 1 && (
        <FilterChips
          label="Filter by type"
          options={types.map((t) => ({ value: t, label: achievementTypeLabel[t] }))}
          value={type}
          onChange={setType}
        />
      )}
      <RevealGroup key={type ?? "all"} className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
        {shown.map((a) => (
          <RevealItem key={a.id}>
            <AchievementCard item={a} />
          </RevealItem>
        ))}
      </RevealGroup>
    </div>
  );
}
