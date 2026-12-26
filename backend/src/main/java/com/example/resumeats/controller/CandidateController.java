package com.example.resumeats.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.resumeats.Entity.Candidate;
import com.example.resumeats.dto.CandidateRequest;
import com.example.resumeats.service.CandidateService;

import jakarta.validation.Valid;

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
import com.example.resumeats.dto.CandidateSearchResponse;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

	private CandidateService candidateService;

	public CandidateController(CandidateService candidateService) {
		this.candidateService = candidateService;
	}
	@PostMapping()
	public ResponseEntity<Candidate> createCandidate(@Valid @RequestBody CandidateRequest request){
		Candidate candidate = new Candidate();
		candidate.setName(request.getName());
		candidate.setEmail(request.getEmail());
		candidate.setPhone(request.getPhone());
		candidate.setGithubUrl(request.getGithubUrl());
		candidate.setLinkedinUrl(request.getLinkedinUrl());
		
		Candidate savedCandidate = candidateService.saveCandidate(candidate,request.getSkillNames());
		
		return ResponseEntity.status(HttpStatus.CREATED).body(savedCandidate);
	}
	
	@GetMapping("/search")
	public ResponseEntity<List<CandidateSearchResponse>> searchByName(@RequestParam String name){
		return ResponseEntity.ok(candidateService.searchCandidatesByName(name));
		
	}
	@GetMapping("/search/skill")
	public ResponseEntity<List<CandidateSearchResponse>> searchBySkill(@RequestParam String skillName){
		return ResponseEntity.ok(candidateService.searchCandidatesBySkill(skillName));
	}
	@GetMapping("/search/by-job")
	public ResponseEntity<List<CandidateSearchResponse>> searchByJobAndMinScore(
	        @RequestParam Long jobId,
	        @RequestParam double minScore) {

	    return ResponseEntity.ok(
	            candidateService.searchCandidateByJobAndMinScore(jobId, minScore)
	    );
	}
	@GetMapping("/page")
	public ResponseEntity<Page<CandidateSearchResponse>> getAllCandidates(
	        @RequestParam(defaultValue = "0") int page,
	        @RequestParam(defaultValue = "10") int size,
	        @RequestParam(defaultValue = "name") String sortBy,
	        @RequestParam(defaultValue = "ASC") String direction) {
		
		if (!List.of("id", "name", "email").contains(sortBy)) {
		    throw new IllegalArgumentException("Invalid sort field: " + sortBy);
		}
		Sort.Direction sortDirection = Sort.Direction.fromString(direction);
		
		
		if (page < 0) {
		    throw new IllegalArgumentException("Page number cannot be negative");
		}
		if (size <= 0) {
		    throw new IllegalArgumentException("Page size must be greater than zero");
		}
		if (size > 100) {
		    throw new IllegalArgumentException("Page size cannot exceed 100");
		}
		Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
		return ResponseEntity.ok(candidateService.getAllCandidates(pageable));
	}
	
	@GetMapping("/search/by-job/page")
	public ResponseEntity<Page<CandidateSearchResponse>> searchByJobAndMinScorePage(
	        @RequestParam Long jobId,
	        @RequestParam double minScore,
	        @RequestParam(defaultValue = "0") int page,
	        @RequestParam(defaultValue = "10") int size,
	        @RequestParam(defaultValue = "candidate.name") String sortBy,
	        @RequestParam(defaultValue = "ASC") String direction) {

		if (!List.of("candidate.id", "candidate.name", "candidate.email").contains(sortBy)) {
		    throw new IllegalArgumentException("Invalid sort field: " + sortBy);
		}

		if (page < 0) {
		    throw new IllegalArgumentException("Page number cannot be negative");
		}

		if (size <= 0 || size > 100) {
		    throw new IllegalArgumentException("Page size must be between 1 and 100");
		}
		Sort.Direction sortDirection = Sort.Direction.fromString(direction);

		Pageable pageable = PageRequest.of(
		        page,
		        size,
		        Sort.by(sortDirection, sortBy)
		);
		
		return ResponseEntity.ok(
		        candidateService.searchCandidateByJobAndMinScore(
		                jobId,
		                minScore,
		                pageable
		        )
		);
	}
}
