"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { keys } from "@/lib/admin/keys";
import { dashboard } from "@/services/admin";
import { ActivityList } from "../activity-list";
import { Pagination } from "../pagination";
import { AdminPageHeader, Card, ErrorPanel, TableSkeleton } from "../ui";

export function ActivityScreen() {
  const [page, setPage] = useState(0);
  const activity = useQuery({
    queryKey: keys.activity(page),
    queryFn: ({ signal }) => dashboard.activity(page, 25, signal),
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <AdminPageHeader title="Activity" description="Every change made in the dashboard, newest first." />
      {activity.isError ? (
        <ErrorPanel error={activity.error} onRetry={() => activity.refetch()} />
      ) : activity.data ? (
        <>
          <Card>
            <ActivityList items={activity.data.items} />
          </Card>
          <Pagination
            page={activity.data.page}
            totalPages={activity.data.totalPages}
            totalItems={activity.data.totalItems}
            onPage={setPage}
            label={["entry", "entries"]}
          />
        </>
      ) : (
        <TableSkeleton rows={8} />
      )}
    </>
  );
}
