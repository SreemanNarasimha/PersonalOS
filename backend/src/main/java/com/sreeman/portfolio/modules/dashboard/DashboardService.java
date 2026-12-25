package com.sreeman.portfolio.modules.dashboard;

import com.sreeman.portfolio.common.activity.AdminActivityRepository;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.dashboard.DashboardDtos.ActivityResponse;
import com.sreeman.portfolio.modules.dashboard.DashboardDtos.DashboardSummary;
import com.sreeman.portfolio.modules.dashboard.DashboardDtos.ProjectCounts;
import java.util.HashMap;
import java.util.Map;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

	private final JdbcClient jdbc;
	private final AdminActivityRepository activity;

	public DashboardService(JdbcClient jdbc, AdminActivityRepository activity) {
		this.jdbc = jdbc;
		this.activity = activity;
	}

	@Transactional(readOnly = true)
	public DashboardSummary summary() {
		Map<String, Long> byStatus = new HashMap<>();
		jdbc.sql("select status, count(*) as n from projects group by status")
			.query(rs -> {
				byStatus.put(rs.getString("status"), rs.getLong("n"));
			});
		long published = byStatus.getOrDefault("PUBLISHED", 0L);
		long draft = byStatus.getOrDefault("DRAFT", 0L);
		long archived = byStatus.getOrDefault("ARCHIVED", 0L);

		return new DashboardSummary(new ProjectCounts(published + draft + archived, published, draft, archived),
				count("select count(*) from achievements where status <> 'ARCHIVED'"),
				count("select count(*) from skills"),
				count("select count(*) from contact_messages where state = 'UNREAD'"),
				count("select count(*) from github_repositories where review_state = 'NEW' and removed_at is null"),
				lastSync(),
				activity.findTop10ByOrderByCreatedAtDescIdDesc().stream().map(ActivityResponse::of).toList());
	}

	@Transactional(readOnly = true)
	public PageResponse<ActivityResponse> activity(Pageable pageable) {
		return PageResponse.of(activity.findAllByOrderByCreatedAtDescIdDesc(pageable), ActivityResponse::of);
	}

	private DashboardDtos.LastSync lastSync() {
		return jdbc.sql("select status, finished_at, repos_added from github_sync_logs where status <> 'RUNNING' order by started_at desc limit 1")
			.query((rs, i) -> new DashboardDtos.LastSync(rs.getString("status"), rs.getTimestamp("finished_at") == null ? null : rs.getTimestamp("finished_at").toInstant(), rs.getInt("repos_added")))
			.optional()
			.orElse(null);
	}

	private long count(String sql) {
		return jdbc.sql(sql).query(Long.class).single();
	}
}
