package com.sreeman.portfolio.modules.github;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "github_repositories")
public class GithubRepository extends BaseEntity {

	@Column(name = "github_id", nullable = false, unique = true)
	private long githubId;
	@Column(name = "owner_login", nullable = false)
	private String ownerLogin;
	@Column(nullable = false)
	private String name;
	@Column(name = "full_name", nullable = false)
	private String fullName;
	private String description;
	@Column(name = "html_url", nullable = false)
	private String htmlUrl;
	@Column(name = "homepage_url")
	private String homepageUrl;
	@Column(name = "primary_language")
	private String primaryLanguage;
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private Map<String, Long> languages = new LinkedHashMap<>();
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private List<String> topics = new ArrayList<>();
	private int stars;
	private int forks;
	@Column(name = "is_fork")
	private boolean fork;
	@Column(name = "is_archived")
	private boolean archived;
	@Column(name = "default_branch")
	private String defaultBranch;
	@Column(name = "repo_pushed_at")
	private Instant repoPushedAt;
	@Column(name = "review_state", nullable = false)
	private String reviewState = "NEW";
	@Column(name = "first_seen_at", nullable = false)
	private Instant firstSeenAt = Instant.now();
	@Column(name = "last_synced_at", nullable = false)
	private Instant lastSyncedAt = Instant.now();
	@Column(name = "removed_at")
	private Instant removedAt;

	protected GithubRepository() {
	}

	GithubRepository(long githubId) {
		this.githubId = githubId;
	}

	/** Copies GitHub-owned fields; review state is never touched by a sync. */
	void refresh(GithubClient.RemoteRepo r, Instant now) {
		ownerLogin = r.ownerLogin();
		name = r.name();
		fullName = r.fullName();
		description = r.description() == null ? null : r.description().substring(0, Math.min(1000, r.description().length()));
		htmlUrl = r.htmlUrl();
		homepageUrl = r.homepage() == null || r.homepage().isBlank() ? null : r.homepage();
		primaryLanguage = r.language();
		topics = r.topics() == null ? new ArrayList<>() : new ArrayList<>(r.topics());
		stars = r.stars();
		forks = r.forks();
		fork = r.fork();
		archived = r.archived();
		defaultBranch = r.defaultBranch();
		repoPushedAt = r.pushedAt();
		lastSyncedAt = now;
		removedAt = null;
	}

	void markRemoved(Instant now) {
		removedAt = now;
	}

	void setReviewState(String state) {
		this.reviewState = state;
	}

	public long getGithubId() { return githubId; }
	public String getOwnerLogin() { return ownerLogin; }
	public String getName() { return name; }
	public String getFullName() { return fullName; }
	public String getDescription() { return description; }
	public String getHtmlUrl() { return htmlUrl; }
	public String getHomepageUrl() { return homepageUrl; }
	public String getPrimaryLanguage() { return primaryLanguage; }
	public Map<String, Long> getLanguages() { return languages; }
	public List<String> getTopics() { return topics; }
	public int getStars() { return stars; }
	public int getForks() { return forks; }
	@com.fasterxml.jackson.annotation.JsonProperty("isFork")
	public boolean isFork() { return fork; }
	@com.fasterxml.jackson.annotation.JsonProperty("isArchived")
	public boolean isArchived() { return archived; }
	public String getDefaultBranch() { return defaultBranch; }
	public Instant getRepoPushedAt() { return repoPushedAt; }
	public String getReviewState() { return reviewState; }
	public Instant getFirstSeenAt() { return firstSeenAt; }
	public Instant getLastSyncedAt() { return lastSyncedAt; }
	public Instant getRemovedAt() { return removedAt; }
}