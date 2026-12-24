package com.example.resumeats.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.resumeats.Entity.MatchResult;
import com.example.resumeats.dto.CandidateRankingResponse;
import com.example.resumeats.dto.MatchResultResponse;
import com.example.resumeats.service.MatchScoringService;

@RestController
@RequestMapping("/api/matches")
public class MatchResultController {

	private final MatchScoringService matchScoringService;

	public MatchResultController(MatchScoringService matchScoringService) {
		
		this.matchScoringService = matchScoringService;
	}
	@PostMapping("/candidates/{candidateId}/jobs/{jobId}")
	public ResponseEntity<MatchResultResponse> calculateMatch(
			@PathVariable long candidateId,
			@PathVariable long jobId){
		
		MatchResult result = matchScoringService.calculateMatch(candidateId, jobId);
		
		MatchResultResponse response = new MatchResultResponse();
		response.setId(result.getId());
		response.setCandidateId(result.getCandidate().getId());
		response.setJobId(result.getJobPosting().getId());
		response.setMatchedSkillsCount(result.getMatchedSkillsCount());
		response.setRequiredSkillsCount(result.getRequiredSkillsCount());
		response.setMatchScore(result.getMatchScore());
		
		return ResponseEntity.ok(response);
	}
	
	@GetMapping("/jobs/{jobId}/ranking")
	public ResponseEntity<List<CandidateRankingResponse>> getRankedCandidates(@PathVariable Long jobId){

		List<CandidateRankingResponse> ranking = matchScoringService.getRankedCandidates(jobId);
		
		return ResponseEntity.ok(ranking);
	}
}
