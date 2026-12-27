package com.example.resumeats.service;

import java.time.Duration;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Keeps visitors from using this server to load pages in bulk. */
@Component
public class JobLinkRateLimiter extends VisitorRateLimiter {

	@Autowired
	public JobLinkRateLimiter(@Value("${job-link.max-per-minute:10}") int limit) {
		this(limit, System::nanoTime);
	}

	JobLinkRateLimiter(int limit, LongSupplier clock) {
		super(limit, Duration.ofMinutes(1), "Too many job links opened", clock);
	}
}
