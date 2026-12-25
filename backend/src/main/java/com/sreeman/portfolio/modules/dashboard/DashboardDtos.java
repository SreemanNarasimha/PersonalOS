package com.sreeman.portfolio.modules.dashboard;

import com.sreeman.portfolio.common.activity.AdminActivity;
import java.time.Instant;
import java.util.List;

public final class DashboardDtos {

	private DashboardDtos() {
	}

	public record ProjectCounts(long total, long published, long draft, long archived) {
	}

	/** Phase 8 (GitHub sync). Null until then. */
	public record LastSync(String status, Instant finishedAt, int reposAdded) {
	}

	public record ActivityResponse(long id, String action, String entityType, Long entityId, String summary,
			Instant createdAt) {

		public static ActivityResponse of(AdminActivity a) {
			return new ActivityResponse(a.getId(), a.getAction(), a.getEntityType(), a.getEntityId(), a.getSummary(),
					a.getCreatedAt());
		}
	}

	public record DashboardSummary(ProjectCounts projects, long achievements, long skills, long unreadMessages,
			long reposAwaitingReview, LastSync lastSync, List<ActivityResponse> recentActivity) {
	}
}
