package com.sreeman.portfolio.modules.github;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.projects.ProjectCategory;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectRequest;
import com.sreeman.portfolio.modules.projects.ProjectRepository;
import com.sreeman.portfolio.modules.projects.ProjectService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Discovers repositories and queues them for review. Nothing is ever published automatically:
 * a repository becomes a DRAFT project only when the owner imports it (SYSTEM_ARCHITECTURE.md §6).
 */
@Service
public class GithubService {

	private final GithubRepositories repos;
	private final GithubSyncLogs logs;
	private final GithubClient client;
	private final ProjectService projects;
	private final ActivityLog activity;
	private final TransactionTemplate tx;

	public GithubService(GithubRepositories repos, GithubSyncLogs logs, GithubClient client, ProjectService projects,
			ActivityLog activity, TransactionTemplate tx) {
		this.repos = repos;
		this.logs = logs;
		this.client = client;
		this.projects = projects;
		this.activity = activity;
		this.tx = tx;
	}

	/** Creates the RUNNING log row, or fails with 409 when a sync is already running. */
	@Transactional
	public GithubSyncLog begin(String trigger) {
		if (!client.configured()) {
			throw new ConflictException("GitHub sync is not configured. Set GITHUB_USERNAME (and GITHUB_TOKEN for higher rate limits).");
		}
		if (logs.existsByStatus("RUNNING")) {
			throw new ConflictException("A sync is already running.");
		}
		return logs.saveAndFlush(new GithubSyncLog(trigger));
	}

	/** Runs the sync for a log created by {@link #begin}; never throws (failures are recorded on the log). */
	public void run(long logId) {
		int calls = 0;
		Integer remaining = null;
		try {
			GithubClient.Result result = client.fetchRepositories();
			calls = result.apiCalls();
			remaining = result.rateLimitRemaining();
			int[] counts = tx.execute(s -> apply(result.repos()));
			tx.executeWithoutResult(s -> finish(logId, "SUCCESS", result.repos().size(), counts[0], counts[1], counts[2], result.apiCalls(), result.rateLimitRemaining(), null));
		}
		catch (RuntimeException ex) {
			final int c = calls;
			final Integer rem = remaining;
			tx.executeWithoutResult(s -> finish(logId, "FAILED", 0, 0, 0, 0, c, rem, ex.getClass().getSimpleName() + ": " + ex.getMessage()));
		}
	}

	int[] apply(List<GithubClient.RemoteRepo> remote) {
		Instant now = Instant.now();
		int added = 0;
		int updated = 0;
		Set<Long> seen = new HashSet<>();
		for (GithubClient.RemoteRepo r : remote) {
			seen.add(r.id());
			Optional<GithubRepository> existing = repos.findByGithubId(r.id());
			if (existing.isPresent()) {
				existing.get().refresh(r, now);
				updated++;
			}
			else {
				GithubRepository fresh = new GithubRepository(r.id());
				fresh.refresh(r, now);
				repos.save(fresh); // review state defaults to NEW: manual approval required
				added++;
			}
		}
		int removed = 0;
		for (GithubRepository r : repos.findByRemovedAtIsNull()) {
			if (!seen.contains(r.getGithubId())) {
				r.markRemoved(now);
				removed++;
			}
		}
		return new int[] { added, updated, removed };
	}

	void finish(long logId, String status, int seen, int added, int updated, int removed, int calls, Integer remaining,
			String error) {
		logs.findById(logId).ifPresent(l -> l.finish(status, seen, added, updated, removed, calls, remaining, error));
	}

	@Transactional(readOnly = true)
	public PageResponse<GithubRepository> search(String state, boolean includeForks, int page, int size) {
		if (state != null && !state.isBlank() && !Set.of("NEW", "IMPORTED", "IGNORED").contains(state)) {
			throw new FieldValidationException("reviewState", "must be NEW, IMPORTED or IGNORED");
		}
		var pr = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "repoPushedAt"));
		return PageResponse.of(repos.search(state == null || state.isBlank() ? null : state, includeForks, pr), r -> r);
	}

	@Transactional(readOnly = true)
	public GithubRepository get(long id) {
		return repos.findById(id).orElseThrow(() -> NotFoundException.of("Repository", id));
	}

	@Transactional(readOnly = true)
	public PageResponse<GithubSyncLog> syncLogs(int page, int size) {
		var pr = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "startedAt"));
		return PageResponse.of(logs.findAll(pr), l -> l);
	}

	public String readme(long id) {
		GithubRepository r = get(id);
		String md = client.readme(r.getOwnerLogin(), r.getName());
		return md == null ? "" : md;
	}

	@Transactional
	public GithubRepository setReviewState(long id, String state) {
		if (!"NEW".equals(state) && !"IGNORED".equals(state)) {
			throw new FieldValidationException("reviewState", "must be NEW or IGNORED");
		}
		GithubRepository r = get(id);
		if ("IMPORTED".equals(r.getReviewState())) {
			throw new ConflictException("This repository is already imported as a project.");
		}
		r.setReviewState(state);
		return r;
	}

	/** Creates a DRAFT project from facts GitHub reports; nothing is invented. */
	@Transactional
	public AdminProjectResponse importRepository(long id, AiDrafter.Draft draft) {
		GithubRepository r = get(id);
		if ("IMPORTED".equals(r.getReviewState())) {
			throw new ConflictException("This repository is already imported.");
		}
		List<String> tech = new ArrayList<>();
		if (r.getPrimaryLanguage() != null) {
			tech.add(r.getPrimaryLanguage());
		}
		r.getTopics().stream().filter(t -> !tech.contains(t)).limit(29).forEach(tech::add);
		String live = r.getHomepageUrl() != null && r.getHomepageUrl().matches("^https?://.+") ? r.getHomepageUrl() : null;
		String summary = r.getDescription() == null || r.getDescription().isBlank()
				? "Imported from GitHub. Add a summary before publishing."
				: r.getDescription().substring(0, Math.min(300, r.getDescription().length()));
		String body = null;
		if (draft != null) {
			summary = draft.summary();
			body = draft.bodyMarkdown();
		}
		ProjectRequest req = new ProjectRequest(humanize(r.getName()), null, summary, body, ProjectCategory.OTHER, null,
				r.getHtmlUrl(), live, null, tech, null, null, null, null, null);
		AdminProjectResponse created = projects.createLinked(req, r.getId());
		r.setReviewState("IMPORTED");
		activity.record(Action.CREATED, "GITHUB_REPOSITORY", r.getId(), "Imported " + r.getFullName() + " as a draft project");
		return created;
	}

	static String humanize(String name) {
		String spaced = name.replaceAll("[-_.]+", " ").trim();
		return spaced.isEmpty() ? name : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
	}
}