package com.sreeman.portfolio.modules.github;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "github_sync_logs")
public class GithubSyncLog extends BaseEntity {

	@Column(name = "trigger_type", nullable = false)
	private String triggerType;
	@Column(nullable = false)
	private String status = "RUNNING";
	@Column(name = "started_at", nullable = false)
	private Instant startedAt = Instant.now();
	@Column(name = "finished_at")
	private Instant finishedAt;
	@Column(name = "repos_seen")
	private int reposSeen;
	@Column(name = "repos_added")
	private int reposAdded;
	@Column(name = "repos_updated")
	private int reposUpdated;
	@Column(name = "repos_removed")
	private int reposRemoved;
	@Column(name = "api_calls")
	private int apiCalls;
	@Column(name = "rate_limit_remaining")
	private Integer rateLimitRemaining;
	@Column(name = "error_message")
	private String errorMessage;

	protected GithubSyncLog() {
	}

	GithubSyncLog(String triggerType) {
		this.triggerType = triggerType;
	}

	void finish(String status, int seen, int added, int updated, int removed, int calls, Integer remaining, String error) {
		this.status = status;
		this.finishedAt = Instant.now();
		this.reposSeen = seen;
		this.reposAdded = added;
		this.reposUpdated = updated;
		this.reposRemoved = removed;
		this.apiCalls = calls;
		this.rateLimitRemaining = remaining;
		this.errorMessage = error == null ? null : error.substring(0, Math.min(2000, error.length()));
	}

	public String getTriggerType() { return triggerType; }
	public String getStatus() { return status; }
	public Instant getStartedAt() { return startedAt; }
	public Instant getFinishedAt() { return finishedAt; }
	public int getReposSeen() { return reposSeen; }
	public int getReposAdded() { return reposAdded; }
	public int getReposUpdated() { return reposUpdated; }
	public int getReposRemoved() { return reposRemoved; }
	public int getApiCalls() { return apiCalls; }
	public Integer getRateLimitRemaining() { return rateLimitRemaining; }
	public String getErrorMessage() { return errorMessage; }
}