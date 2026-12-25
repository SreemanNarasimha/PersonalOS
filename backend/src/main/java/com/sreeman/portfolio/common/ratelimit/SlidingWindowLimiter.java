package com.sreeman.portfolio.common.ratelimit;

import com.sreeman.portfolio.common.exception.RateLimitedException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory sliding-window counter: at most {@code max} events per key within {@code window}. */
public class SlidingWindowLimiter {

	private static final int MAX_KEYS = 10_000;

	private final int max;
	private final Duration window;
	private final Clock clock;
	private final Map<String, Deque<Instant>> events = new ConcurrentHashMap<>();

	public SlidingWindowLimiter(int max, Duration window, Clock clock) {
		this.max = max;
		this.window = window;
		this.clock = clock;
	}

	/**
	 * Records one event for {@code key}, or throws {@link RateLimitedException}
	 * (without recording) if the key has used up its allowance.
	 */
	public void acquire(String key) {
		if (events.size() > MAX_KEYS) {
			evictExpired();
		}
		Instant now = clock.instant();
		Duration[] wait = { Duration.ZERO };
		events.compute(key, (k, q) -> {
			Deque<Instant> deque = q == null ? new ArrayDeque<>() : q;
			while (!deque.isEmpty() && !deque.peekFirst().isAfter(now.minus(window))) {
				deque.pollFirst();
			}
			if (deque.size() >= max) {
				wait[0] = Duration.between(now, deque.peekFirst().plus(window));
			}
			else {
				deque.addLast(now);
			}
			return deque;
		});
		if (!wait[0].isZero() && !wait[0].isNegative()) {
			throw new RateLimitedException(wait[0]);
		}
	}

	/** Drops keys whose events have all expired; runs automatically once the map grows past MAX_KEYS. */
	public void evictExpired() {
		Instant cutoff = clock.instant().minus(window);
		events.entrySet().removeIf(e -> {
			synchronized (e.getValue()) {
				return e.getValue().isEmpty() || !e.getValue().peekLast().isAfter(cutoff);
			}
		});
	}

	public void clear() {
		events.clear();
	}
}
