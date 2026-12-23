package com.example.resumeats.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.resumeats.Entity.JobPosting;
import com.example.resumeats.dto.JobPostingRequest;
import com.example.resumeats.service.JobPostingService;

@RestController
@RequestMapping("/api/jobs")
public class JobPostingController {

	private final JobPostingService jobPostingService;

	public JobPostingController(JobPostingService jobPostingService) {
		this.jobPostingService = jobPostingService;
	}
	
	@PostMapping()
	public ResponseEntity<JobPosting> createJob(@RequestBody JobPostingRequest request){
		
		JobPosting job = new JobPosting();
		job.setTitle(request.getTitle());
		job.setDescription(request.getDescription());
		
		JobPosting savedJob = jobPostingService.saveJobPosting(job, request.getRequiredSkillNames());
		
		return ResponseEntity.status(HttpStatus.CREATED).body(savedJob);
	}
	
}
