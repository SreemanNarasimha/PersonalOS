package com.sreeman.portfolio.common.revalidation;

import com.sreeman.portfolio.config.AppProperties;
import java.time.Duration;
import java.util.Map;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls the frontend's /internal/revalidate after a content change commits.
 * Failures are logged and never roll back the change: pages fall back to their
 * one-hour cache lifetime (SYSTEM_ARCHITECTURE.md §3.1).
 */
@Component
public class RevalidationListener {

	private static final Logger log = LoggerFactory.getLogger(RevalidationListener.class);
	private static final int MAX_ATTEMPTS = 3;

	private final AppProperties props;
	private final RestClient client;

	public RevalidationListener(AppProperties props) {
		this.props = props;
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(3));
		factory.setReadTimeout(Duration.ofSeconds(5));
		this.client = RestClient.builder().requestFactory(factory).build();
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void onContentChanged(ContentChangedEvent event) {
		if (!props.revalidationEnabled()) {
			log.debug("Revalidation disabled (FRONTEND_URL or REVALIDATE_SECRET not set); tags {}", event.tags());
			return;
		}
		var tags = new TreeSet<>(event.tags());
		String url = props.frontendUrl().replaceAll("/+$", "") + "/internal/revalidate";
		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
			try {
				client.post()
					.uri(url)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + props.revalidateSecret())
					.contentType(MediaType.APPLICATION_JSON)
					.body(Map.of("tags", tags))
					.retrieve()
					.toBodilessEntity();
				log.info("Revalidated frontend tags {}", tags);
				return;
			}
			catch (RestClientException ex) {
				log.warn("Revalidation attempt {}/{} for {} failed: {}", attempt, MAX_ATTEMPTS, tags, ex.getMessage());
				sleep(attempt * 500L);
			}
		}
	}

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
		}
	}
}
