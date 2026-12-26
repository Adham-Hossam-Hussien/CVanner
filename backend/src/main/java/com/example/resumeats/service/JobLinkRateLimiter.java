package com.example.resumeats.service;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.resumeats.exception.TooManyRequestsException;

/**
 * Limits how many job links one visitor can open per minute, so nobody can use this server to load
 * pages in bulk. The counts live in memory: they reset on a restart, and each server keeps its own.
 */
@Component
public class JobLinkRateLimiter {

	static final String TOO_MANY = "Too many job links opened";

	private static final long WINDOW = Duration.ofMinutes(1).toNanos();

	private final int limit;
	private final LongSupplier clock;
	private final Map<String, Integer> counts = new HashMap<>();
	private long windowStart;

	@Autowired
	public JobLinkRateLimiter(@Value("${job-link.max-per-minute:10}") int limit) {
		this(limit, System::nanoTime);
	}

	JobLinkRateLimiter(int limit, LongSupplier clock) {
		if (limit < 1) {
			throw new IllegalArgumentException("job-link.max-per-minute must be at least 1");
		}
		this.limit = limit;
		this.clock = clock;
		this.windowStart = clock.getAsLong();
	}

	/** Counts one link for this address, or throws when it has used up this minute's links. */
	public synchronized void count(String address) {
		long now = clock.getAsLong();
		// Everyone shares the same minute, so old counts can be dropped all at once
		if (now - windowStart >= WINDOW) {
			counts.clear();
			windowStart = now;
		}
		if (counts.merge(visitor(address), 1, Integer::sum) > limit) {
			long left = WINDOW - (now - windowStart);
			throw new TooManyRequestsException(TOO_MANY, Math.ceilDiv(left, 1_000_000_000L));
		}
	}

	// One IPv6 connection usually gets a whole /64 range, so that counts as one visitor
	private static String visitor(String address) {
		if (!address.contains(":")) {
			return address;
		}
		try {
			InetAddress parsed = InetAddress.getByName(address);
			return parsed instanceof Inet6Address
					? Arrays.toString(Arrays.copyOf(parsed.getAddress(), 8))
					: parsed.getHostAddress();
		} catch (UnknownHostException e) {
			return address;
		}
	}
}
