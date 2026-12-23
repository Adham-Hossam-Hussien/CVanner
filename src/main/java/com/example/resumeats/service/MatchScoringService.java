package com.example.resumeats.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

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
	public MatchResult calculateMatch(Long candidateId,Long jobId) {
		
		Candidate candidate = candidateRepository.findById(candidateId).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND,"Candidate not found"));
		
		JobPosting job = jobPostingRepository.findById(jobId).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND,"Job not found"));
		
		Set<String> candidateSkills = candidate.getSkills()
		        .stream()
		        .map((Skill skill) -> normalize(skill.getName()))
		        .collect(Collectors.toSet());

		Set<String> requiredSkills = job.getRequiredSkills()
		        .stream()
		        .map((Skill skill) -> normalize(skill.getName()))
		        .collect(Collectors.toSet());
		

        if (requiredSkills.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Job has no required skills"
            );
        }
        
        long matchedCount = requiredSkills.stream().filter(candidateSkills::contains).count();
        
        int requiredCount = requiredSkills.size();
        
        double matchScore = (matchedCount*100.0)/requiredCount;
		
        // Find an existing result or create a new one
        MatchResult result= matchResultRepository.findByCandidate_IdAndJobPosting_Id(candidateId, jobId)
        		.orElseGet(MatchResult::new);
        
        	result.setCandidate(candidate);
        	result.setJobPosting(job);
        	result.setMatchedSkillsCount((int)matchedCount);
        	result.setRequiredSkillsCount(requiredCount);
        	result.setMatchScore(Math.round(matchScore * 100.0)/100.0);
        	
        	return matchResultRepository.save(result);
        		
        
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
}
