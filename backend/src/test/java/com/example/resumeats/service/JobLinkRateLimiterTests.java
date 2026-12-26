package com.example.resumeats.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import com.example.resumeats.exception.TooManyRequestsException;

class JobLinkRateLimiterTests {

	private final AtomicLong now = new AtomicLong(Long.MAX_VALUE - 5);
	private final JobLinkRateLimiter limiter = new JobLinkRateLimiter(2, now::get);

	private void assertRefused(String address, long retryAfter) {
		assertThatThrownBy(() -> limiter.count(address))
				.isInstanceOfSatisfying(TooManyRequestsException.class, e -> org.assertj.core.api.Assertions
						.assertThat(e.getRetryAfterSeconds()).isEqualTo(retryAfter));
	}

	@Test
	void refusesMoreThanTheLimitUntilTheMinuteIsOver() {
		limiter.count("203.0.113.1");
		now.addAndGet(Duration.ofSeconds(20).toNanos());
		limiter.count("203.0.113.1");

		assertRefused("203.0.113.1", 40);
		assertThatCode(() -> limiter.count("203.0.113.2")).doesNotThrowAnyException();

		now.addAndGet(Duration.ofSeconds(40).toNanos());
		assertThatCode(() -> limiter.count("203.0.113.1")).doesNotThrowAnyException();
	}

	@Test
	void countsAnIpv6RangeAsOneVisitor() {
		limiter.count("2001:db8:1:1::1");
		limiter.count("2001:db8:1:1:ffff::2");

		assertRefused("2001:db8:1:1::3", 60);
		assertThatCode(() -> limiter.count("2001:db8:1:2::1")).doesNotThrowAnyException();
	}
}
