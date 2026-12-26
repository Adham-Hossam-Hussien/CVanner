package com.example.resumeats.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import com.example.resumeats.dto.MatchResultResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.resumeats.Entity.Candidate;
import com.example.resumeats.Entity.JobPosting;
import com.example.resumeats.Entity.MatchResult;
import com.example.resumeats.Entity.Skill;
import com.example.resumeats.dto.CandidateRankingResponse;
import com.example.resumeats.repository.CandidateRepository;
import com.example.resumeats.repository.JobPostingRepository;
import com.example.resumeats.repository.MatchResultRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
@Service
public class MatchScoringService {

	
	private final CandidateRepository candidateRepository;
	private final JobPostingRepository jobPostingRepository;
	private final MatchResultRepository matchResultRepository;
	private final SecureRandom secureRandom = new SecureRandom();
	
	public MatchScoringService(CandidateRepository candidateRepository, JobPostingRepository jobPostingRepository,
			MatchResultRepository matchResultRepository) {
		this.candidateRepository = candidateRepository;
		this.jobPostingRepository = jobPostingRepository;
		this.matchResultRepository = matchResultRepository;
	}
	
	@Transactional
	public MatchResultResponse  calculateMatch(Long candidateId,Long jobId) {
		

	    Candidate candidate = candidateRepository.findById(candidateId)
	            .orElseThrow(() -> new ResponseStatusException(
	                    HttpStatus.NOT_FOUND, "Candidate not found"));

	    JobPosting job = jobPostingRepository.findById(jobId)
	            .orElseThrow(() -> new ResponseStatusException(
	                    HttpStatus.NOT_FOUND, "Job not found"));

	    Set<String> candidateSkills = candidate.getSkills().stream()
	            .map(skill -> normalize(skill.getName()))
	            .collect(Collectors.toSet());

	    Set<String> requiredSkills = job.getRequiredSkills().stream()
	            .map(skill -> normalize(skill.getName()))
	            .collect(Collectors.toSet());

	    if (requiredSkills.isEmpty()) {
	        throw new ResponseStatusException(
	                HttpStatus.BAD_REQUEST, "Job has no required skills");
	    }

	    long matchedCount = requiredSkills.stream()
	            .filter(candidateSkills::contains)
	            .count();

	    int requiredCount = requiredSkills.size();

	    double matchScore = (matchedCount * 100.0) / requiredCount;

	    MatchResult result = matchResultRepository
	            .findByCandidate_IdAndJobPosting_Id(candidateId, jobId)
	            .orElseGet(MatchResult::new);

	    result.setCandidate(candidate);
	    result.setJobPosting(job);
	    result.setMatchedSkillsCount((int) matchedCount);
	    result.setRequiredSkillsCount(requiredCount);
	    result.setMatchScore(Math.round(matchScore * 100.0) / 100.0);

	    // Generate a new delete code
	    String deleteCode = generateDeleteCode();

	    // Store only the hash
	    result.setDeleteCodeHash(hashDeleteCode(deleteCode));

	    result = matchResultRepository.save(result);

	    // Build response
	    MatchResultResponse response = new MatchResultResponse();

	    response.setId(result.getId());
	    response.setCandidateId(candidate.getId());
	    response.setJobId(job.getId());
	    response.setMatchScore(result.getMatchScore());
	    response.setMatchedSkillsCount(result.getMatchedSkillsCount());
	    response.setRequiredSkillsCount(result.getRequiredSkillsCount());
	    response.setDeleteCode(deleteCode);

	    return response;
	}
	
	  private String normalize(String skillName) {
	        return skillName.trim().toLowerCase(Locale.ROOT);
	    }
	  
	  @Transactional(readOnly = true)
	  public List<CandidateRankingResponse> getRankedCandidates(Long jobId){
		  
		  if (!jobPostingRepository.existsById(jobId)) {
		        throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Job posting not found");
		    }
		  
		  List<MatchResult> results = matchResultRepository.findByJobPosting_IdOrderByMatchScoreDescMatchedSkillsCountDesc(jobId);
		  
		  List<CandidateRankingResponse> ranking = new ArrayList<>();
		  
		  int rank = 1;
		  
		  for (MatchResult result : results) {
			  CandidateRankingResponse response = new CandidateRankingResponse();
			  
			  response.setRank(rank++);
			  response.setCandidateId(result.getCandidate().getId());
		      response.setCandidateName(result.getCandidate().getName());
		      response.setEmail(result.getCandidate().getEmail());
		      response.setMatchScore(result.getMatchScore());
		      response.setMatchedSkillsCount(result.getMatchedSkillsCount());
		      response.setRequiredSkillsCount(result.getRequiredSkillsCount());

		      ranking.add(response);
		  }
		  
		  return ranking;
		  
	  }
	  
	  
	  private String generateDeleteCode() {
		  byte[] randomBytes = new byte[32];
		  secureRandom.nextBytes(randomBytes);
		  
		  return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	  }
	  private String hashDeleteCode(String deleteCode) {
		    try {
		        MessageDigest digest = MessageDigest.getInstance("SHA-256");

		        byte[] hashBytes = digest.digest(
		                deleteCode.getBytes(StandardCharsets.UTF_8)
		        );

		        return HexFormat.of().formatHex(hashBytes);

		    } catch (NoSuchAlgorithmException e) {
		        throw new IllegalStateException("SHA-256 algorithm not available", e);
		    }
		}
	  private boolean isValidDeleteCode(String rawCode, String storedHash) {
		    if (rawCode == null || rawCode.isBlank() || storedHash == null) {
		        return false;
		    }

		    String submittedHash = hashDeleteCode(rawCode);

		    return MessageDigest.isEqual(
		            submittedHash.getBytes(StandardCharsets.UTF_8),
		            storedHash.getBytes(StandardCharsets.UTF_8)
		    );
		}
	  
	  @Transactional
	  public void deleteCheck(Long matchId, String deleteCode) {

	      MatchResult result = matchResultRepository.findById(matchId)
	              .orElseThrow(() -> new ResponseStatusException(
	                      HttpStatus.NOT_FOUND, "Check not found"));

	      if (!isValidDeleteCode(deleteCode, result.getDeleteCodeHash())) {
	          throw new ResponseStatusException(
	                  HttpStatus.NOT_FOUND, "Check not found or invalid delete code");
	      }

	      Long candidateId = result.getCandidate().getId();
	      Long jobId = result.getJobPosting().getId();

	      // Delete the check first
	      matchResultRepository.delete(result);
	      matchResultRepository.flush();

	      // Delete candidate only if no other checks use it
	      if (matchResultRepository.countByCandidate_Id(candidateId) == 0) {
	          candidateRepository.deleteById(candidateId);
	      }

	      // Delete job only if no other checks use it
	      if (matchResultRepository.countByJobPosting_Id(jobId) == 0) {
	          jobPostingRepository.deleteById(jobId);
	      }
	  }
}
