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
@Service
public class MatchScoringService {

	
	private final CandidateRepository candidateRepository;
	private final JobPostingRepository jobPostingRepository;
	private final MatchResultRepository matchResultRepository;
	
	public MatchScoringService(CandidateRepository candidateRepository, JobPostingRepository jobPostingRepository,
			MatchResultRepository matchResultRepository) {
		this.candidateRepository = candidateRepository;
		this.jobPostingRepository = jobPostingRepository;
		this.matchResultRepository = matchResultRepository;
	}
	
	@Transactional
	public MatchResultResponse  calculateMatch(Long candidateId,Long jobId, String cvCode) {
		

	    // The numbers are easy to guess, so only the visitor who uploaded the CV may use it.
	    // A wrong code gets the same answer as a CV that doesn't exist.
	    Candidate candidate = candidateRepository.findById(candidateId)
	            .filter(found -> SecretCodes.matches(cvCode, found.getCvCodeHash()))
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
	    String deleteCode = SecretCodes.create();

	    // Store only the hash
	    result.setDeleteCodeHash(SecretCodes.hash(deleteCode));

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
	  
	  
	  @Transactional
	  public void deleteCheck(Long matchId, String deleteCode) {

	      MatchResult result = matchResultRepository.findById(matchId)
	              .orElseThrow(() -> new ResponseStatusException(
	                      HttpStatus.NOT_FOUND, "Check not found"));

	      if (!SecretCodes.matches(deleteCode, result.getDeleteCodeHash())) {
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

	  /**
	   * Deletes a CV with every check made with it, also when a check never finished.
	   * False when there is no such CV or the code is wrong.
	   */
	  @Transactional
	  public boolean deleteCv(Long candidateId, String cvCode) {
	      Candidate candidate = candidateRepository.findById(candidateId)
	              .filter(found -> SecretCodes.matches(cvCode, found.getCvCodeHash()))
	              .orElse(null);
	      if (candidate == null) {
	          return false;
	      }

	      List<MatchResult> checks = matchResultRepository.findByCandidate_Id(candidateId);
	      Set<Long> jobIds = checks.stream()
	              .map(check -> check.getJobPosting().getId())
	              .collect(Collectors.toSet());

	      matchResultRepository.deleteAll(checks);
	      matchResultRepository.flush();
	      candidateRepository.delete(candidate);

	      for (Long jobId : jobIds) {
	          if (matchResultRepository.countByJobPosting_Id(jobId) == 0) {
	              jobPostingRepository.deleteById(jobId);
	          }
	      }
	      return true;
	  }
}
