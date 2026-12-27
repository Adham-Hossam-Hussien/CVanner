package com.example.resumeats.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
	        @PathVariable long jobId,
	        @RequestHeader(name = "X-CV-Code", required = false) String cvCode) {

	    MatchResultResponse response =
	            matchScoringService.calculateMatch(candidateId, jobId, cvCode);

	    return ResponseEntity.ok(response);
	}

	
	@GetMapping("/jobs/{jobId}/ranking")
	public ResponseEntity<List<CandidateRankingResponse>> getRankedCandidates(@PathVariable Long jobId){

		List<CandidateRankingResponse> ranking = matchScoringService.getRankedCandidates(jobId);
		
		return ResponseEntity.ok(ranking);
	}
	
	@DeleteMapping("/candidates/{candidateId}")
	public ResponseEntity<Map<String, String>> deleteCv(
	        @PathVariable Long candidateId,
	        @RequestHeader(name = "X-CV-Code", required = false) String cvCode) {

	    if (!matchScoringService.deleteCv(candidateId, cvCode)) {
	        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "CV not found"));
	    }
	    return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{matchId}")
	public ResponseEntity<Void> deleteCheck(
	        @PathVariable Long matchId,
	        @RequestHeader("X-Delete-Code") String deleteCode) {

	    matchScoringService.deleteCheck(matchId, deleteCode);

	    return ResponseEntity.noContent().build();
	}
}
