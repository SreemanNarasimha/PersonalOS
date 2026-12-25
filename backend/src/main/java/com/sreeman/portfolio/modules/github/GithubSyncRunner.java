package com.sreeman.portfolio.modules.github;

import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs syncs off the request thread and on a daily schedule (skipped when GitHub is not configured). */
@Component
@EnableScheduling
public class GithubSyncRunner {

	private final GithubService service;
	private final GithubClient client;

	public GithubSyncRunner(GithubService service, GithubClient client) {
		this.service = service;
		this.client = client;
	}

	@Async
	public void runAsync(long logId) {
		service.run(logId);
	}

	@Scheduled(cron = "${app.github.cron:0 0 3 * * *}")
	void scheduled() {
		if (!client.configured()) {
			return;
		}
		try {
			service.run(service.begin("SCHEDULED").getId());
		}
		catch (RuntimeException ignored) {
			// already running or not configured: nothing to do
		}
	}
}