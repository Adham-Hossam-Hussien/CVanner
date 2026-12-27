package com.example.resumeats.service;

import java.time.Duration;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Keeps visitors from filling the database and using up the server with CVs. */
@Component
public class UploadRateLimiter extends VisitorRateLimiter {

	@Autowired
	public UploadRateLimiter(@Value("${upload.max-per-hour:30}") int limit) {
		this(limit, System::nanoTime);
	}

	UploadRateLimiter(int limit, LongSupplier clock) {
		super(limit, Duration.ofHours(1), "Too many CVs uploaded", clock);
	}
}
