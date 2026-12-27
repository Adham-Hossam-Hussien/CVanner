package com.example.resumeats.controller;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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
import com.example.resumeats.dto.FindSkillsRequest;
import com.example.resumeats.dto.FoundSkill;
import com.example.resumeats.dto.JobLinkRequest;
import com.example.resumeats.dto.JobLinkResponse;
import com.example.resumeats.dto.JobPostingRequest;
import com.example.resumeats.service.CleanText;
import com.example.resumeats.service.JobLinkRateLimiter;
import com.example.resumeats.service.JobLinkService;
import com.example.resumeats.service.JobPostingService;
import com.example.resumeats.service.ResumeSkillsExtractionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/jobs")
public class JobPostingController {

	private final JobPostingService jobPostingService;
	private final JobLinkService jobLinkService;
	private final JobLinkRateLimiter jobLinkRateLimiter;
	private final ResumeSkillsExtractionService skillsExtractionService;

	public JobPostingController(JobPostingService jobPostingService, JobLinkService jobLinkService,
			JobLinkRateLimiter jobLinkRateLimiter, ResumeSkillsExtractionService skillsExtractionService) {
		this.jobPostingService = jobPostingService;
		this.jobLinkService = jobLinkService;
		this.jobLinkRateLimiter = jobLinkRateLimiter;
		this.skillsExtractionService = skillsExtractionService;
	}
	
	@PostMapping()
	public ResponseEntity<JobPosting> createJob(@Valid @RequestBody JobPostingRequest request){
		
		String title = CleanText.oneLine(request.getTitle());
		Set<String> skillNames = request.getRequiredSkillNames().stream().map(CleanText::oneLine)
				.filter(skill -> !skill.isEmpty()).collect(Collectors.toSet());
		if (title.isEmpty() || skillNames.isEmpty()) {
			throw new IllegalArgumentException("Job title and skills are required");
		}
		JobPosting job = new JobPosting();
		job.setTitle(title);
		job.setDescription(request.getDescription());
		
		JobPosting savedJob = jobPostingService.saveJobPosting(job, skillNames);
		
		return ResponseEntity.status(HttpStatus.CREATED).body(savedJob);
	}
	// Returns the text of a job offer page. Nothing is saved.
	@PostMapping("/read-link")
	public ResponseEntity<JobLinkResponse> readLink(@RequestBody JobLinkRequest request, HttpServletRequest visitor) {
		jobLinkRateLimiter.count(visitor.getRemoteAddr());
		return ResponseEntity.ok(new JobLinkResponse(jobLinkService.readOffer(request.url())));
	}

	// Returns the skills a job offer names. Nothing is saved.
	@PostMapping("/find-skills")
	public ResponseEntity<List<FoundSkill>> findSkills(@RequestBody FindSkillsRequest request) {
		return ResponseEntity.ok(skillsExtractionService.findOfferSkills(request.text()));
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
