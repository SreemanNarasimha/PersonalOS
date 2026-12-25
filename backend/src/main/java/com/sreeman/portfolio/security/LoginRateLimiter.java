package com.sreeman.portfolio.security;

import com.sreeman.portfolio.common.exception.RateLimitedException;
import com.sreeman.portfolio.config.AppProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Sliding-window limiter for failed logins, keyed by client IP and by email
 * (default 5 failures per 15 minutes each). In-memory: fine for the single
 * backend instance this project runs.
 */
@Component
public class LoginRateLimiter {

	private final int maxAttempts;
	private final Duration window;
	private final Clock clock;
	private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

	@Autowired
	public LoginRateLimiter(AppProperties props) {
		this(props.login().maxAttempts(), props.login().window(), Clock.systemUTC());
	}

	LoginRateLimiter(int maxAttempts, Duration window, Clock clock) {
		this.maxAttempts = maxAttempts;
		this.window = window;
		this.clock = clock;
	}

	/** Throws {@link RateLimitedException} if either key has used up its attempts. */
	public void check(String ip, String email) {
		Duration byIp = retryAfter(ipKey(ip));
		Duration byEmail = retryAfter(emailKey(email));
		Duration wait = byIp.compareTo(byEmail) >= 0 ? byIp : byEmail;
		if (!wait.isZero()) {
			throw new RateLimitedException(wait);
		}
	}

	public void recordFailure(String ip, String email) {
		Instant now = clock.instant();
		for (String key : new String[] { ipKey(ip), emailKey(email) }) {
			failures.compute(key, (k, q) -> {
				Deque<Instant> deque = q == null ? new ArrayDeque<>() : q;
				prune(deque, now);
				deque.addLast(now);
				return deque;
			});
		}
	}

	public void recordSuccess(String email) {
		failures.remove(emailKey(email));
	}

	/** Forgets all failures. Used by tests; the app itself never calls it. */
	public void clear() {
		failures.clear();
	}

	private Duration retryAfter(String key) {
		Instant now = clock.instant();
		Deque<Instant> deque = failures.computeIfPresent(key, (k, q) -> {
			prune(q, now);
			return q.isEmpty() ? null : q;
		});
		if (deque == null || deque.size() < maxAttempts) {
			return Duration.ZERO;
		}
		synchronized (deque) {
			Instant oldestRelevant = deque.toArray(Instant[]::new)[deque.size() - maxAttempts];
			Duration wait = Duration.between(now, oldestRelevant.plus(window));
			return wait.isNegative() ? Duration.ZERO : wait;
		}
	}

	private void prune(Deque<Instant> deque, Instant now) {
		synchronized (deque) {
			while (!deque.isEmpty() && !deque.peekFirst().isAfter(now.minus(window))) {
				deque.pollFirst();
			}
		}
	}

	private static String ipKey(String ip) {
		return "ip:" + ip;
	}

	private static String emailKey(String email) {
		return "email:" + (email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
	}
}
