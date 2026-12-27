package com.example.resumeats.service;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

import com.example.resumeats.exception.TooManyRequestsException;

/**
 * Limits how often one visitor can do something in a stretch of time. The counts live in memory:
 * they reset on a restart, and each server keeps its own.
 */
abstract class VisitorRateLimiter {

	private final int limit;
	private final long window;
	private final String refusal;
	private final LongSupplier clock;
	private final Map<String, Integer> counts = new HashMap<>();
	private long windowStart;

	VisitorRateLimiter(int limit, Duration window, String refusal, LongSupplier clock) {
		if (limit < 1) {
			throw new IllegalArgumentException("The limit per visitor must be at least 1");
		}
		this.limit = limit;
		this.window = window.toNanos();
		this.refusal = refusal;
		this.clock = clock;
		this.windowStart = clock.getAsLong();
	}

	/** Counts one use for this address, or throws when it has used up its limit. */
	public synchronized void count(String address) {
		long now = clock.getAsLong();
		// Everyone shares the same window, so old counts can be dropped all at once
		if (now - windowStart >= window) {
			counts.clear();
			windowStart = now;
		}
		if (counts.merge(visitor(address), 1, Integer::sum) > limit) {
			long left = window - (now - windowStart);
			throw new TooManyRequestsException(refusal, Math.ceilDiv(left, 1_000_000_000L));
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
