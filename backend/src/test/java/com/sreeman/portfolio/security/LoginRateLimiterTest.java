package com.sreeman.portfolio.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sreeman.portfolio.common.exception.RateLimitedException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginRateLimiterTest {

	/** A clock the test moves by hand. */
	static final class TestClock extends Clock {

		private Instant now = Instant.parse("2026-12-17T10:00:00Z");

		void advance(Duration d) {
			now = now.plus(d);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	}

	private final TestClock clock = new TestClock();
	private final LoginRateLimiter limiter = new LoginRateLimiter(5, Duration.ofMinutes(15), clock);

	@Test
	void allowsFourFailuresAndBlocksAfterTheFifth() {
		for (int i = 0; i < 4; i++) {
			limiter.recordFailure("1.1.1.1", "a@x.dev");
		}
		assertThatCode(() -> limiter.check("1.1.1.1", "a@x.dev")).doesNotThrowAnyException();
		limiter.recordFailure("1.1.1.1", "a@x.dev");
		assertThatThrownBy(() -> limiter.check("1.1.1.1", "a@x.dev")).isInstanceOf(RateLimitedException.class);
	}

	@Test
	void blocksPerEmailAcrossIpsAndPerIpAcrossEmails() {
		for (int i = 0; i < 5; i++) {
			limiter.recordFailure("10.0.0." + i, "victim@x.dev");
		}
		assertThatThrownBy(() -> limiter.check("10.0.0.99", "VICTIM@x.dev")).isInstanceOf(RateLimitedException.class);

		for (int i = 0; i < 5; i++) {
			limiter.recordFailure("2.2.2.2", "user" + i + "@x.dev");
		}
		assertThatThrownBy(() -> limiter.check("2.2.2.2", "fresh@x.dev")).isInstanceOf(RateLimitedException.class);
		assertThatCode(() -> limiter.check("3.3.3.3", "fresh@x.dev")).doesNotThrowAnyException();
	}

	@Test
	void windowSlidesAndRetryAfterCountsDown() {
		for (int i = 0; i < 5; i++) {
			limiter.recordFailure("1.1.1.1", "a@x.dev");
			clock.advance(Duration.ofMinutes(1));
		}
		// The oldest failure was at minute 0, so the block lifts at minute 15; it is now minute 5
		assertThatThrownBy(() -> limiter.check("1.1.1.1", "a@x.dev"))
			.isInstanceOfSatisfying(RateLimitedException.class,
					ex -> assertThat(ex.getRetryAfter()).isEqualTo(Duration.ofMinutes(10)));

		clock.advance(Duration.ofMinutes(10));
		assertThatCode(() -> limiter.check("1.1.1.1", "a@x.dev")).doesNotThrowAnyException();
	}

	@Test
	void successClearsTheEmailButNotTheIp() {
		for (int i = 0; i < 5; i++) {
			limiter.recordFailure("1.1.1.1", "a@x.dev");
		}
		limiter.recordSuccess("a@x.dev");
		assertThatCode(() -> limiter.check("9.9.9.9", "a@x.dev")).doesNotThrowAnyException();
		assertThatThrownBy(() -> limiter.check("1.1.1.1", "b@x.dev")).isInstanceOf(RateLimitedException.class);
	}
}
