package com.example.resumeats.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.resumeats.Entity.JobPosting;
import com.example.resumeats.dto.JobLinkRequest;
import com.example.resumeats.dto.JobLinkResponse;
import com.example.resumeats.dto.JobPostingRequest;
import com.example.resumeats.service.JobLinkRateLimiter;
import com.example.resumeats.service.JobLinkService;
import com.example.resumeats.service.JobPostingService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/jobs")
public class JobPostingController {

	private final JobPostingService jobPostingService;
	private final JobLinkService jobLinkService;
	private final JobLinkRateLimiter jobLinkRateLimiter;

	public JobPostingController(JobPostingService jobPostingService, JobLinkService jobLinkService,
			JobLinkRateLimiter jobLinkRateLimiter) {
		this.jobPostingService = jobPostingService;
		this.jobLinkService = jobLinkService;
		this.jobLinkRateLimiter = jobLinkRateLimiter;
	}
	
	@PostMapping()
	public ResponseEntity<JobPosting> createJob(@RequestBody JobPostingRequest request){
		
		JobPosting job = new JobPosting();
		job.setTitle(request.getTitle());
		job.setDescription(request.getDescription());
		
		JobPosting savedJob = jobPostingService.saveJobPosting(job, request.getRequiredSkillNames());
		
		return ResponseEntity.status(HttpStatus.CREATED).body(savedJob);
	}
	// Returns the text of a job offer page. Nothing is saved.
	@PostMapping("/read-link")
	public ResponseEntity<JobLinkResponse> readLink(@RequestBody JobLinkRequest request, HttpServletRequest visitor) {
		jobLinkRateLimiter.count(visitor.getRemoteAddr());
		return ResponseEntity.ok(new JobLinkResponse(jobLinkService.readOffer(request.url())));
	}

	@GetMapping("/page")
	public ResponseEntity<Page<JobPosting>> searchJob(@RequestParam String title,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "title") String sortBy,
			@RequestParam(defaultValue = "ASC") String direction){
		if (!List.of("id", "title").contains(sortBy)) {
		    throw new IllegalArgumentException("Invalid sort field: " + sortBy);
		}

		if (page < 0) {
		    throw new IllegalArgumentException("Page number cannot be negative");
		}

		if (size <= 0 || size > 100) {
		    throw new IllegalArgumentException("Page size must be between 1 and 100");
		}

		if (title == null || title.isBlank()) {
		    throw new IllegalArgumentException("Job title cannot be empty");
		}
		
		Sort.Direction sortDirection = Sort.Direction.fromString(direction);
		Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
		
		 return ResponseEntity.ok(jobPostingService.findByJobTitle(title, pageable));
		
	}
}
