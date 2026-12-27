package com.example.resumeats.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.resumeats.dto.CandidateSearchResponse;
import com.example.resumeats.Entity.Candidate;
import com.example.resumeats.Entity.Skill;
import com.example.resumeats.dto.ResumeContactInfo;
import com.example.resumeats.repository.CandidateRepository;
import com.example.resumeats.repository.MatchResultRepository;
import com.example.resumeats.repository.SkillRepository;

@Service
public class CandidateService {

	
	final CandidateRepository candidateRepository;
	final SkillRepository skillRepository;
	final MatchResultRepository matchRepository;
	
	public CandidateService(CandidateRepository candidateRepository, SkillRepository skillRepository, MatchResultRepository matchRepository) {
		
		this.candidateRepository = candidateRepository;
		this.skillRepository = skillRepository;
		this.matchRepository = matchRepository;
		
	}
	@Transactional
	public Candidate saveCandidate(Candidate candidate,Set<String> skillNames) {
		Set<Skill> skills = new HashSet<>();
		for (String skillName : skillNames) {
			if (skillName==null || skillName.isBlank()) {
				continue;
			}
			String normalizedName = skillName.trim();
			
			Skill skill = skillRepository.findByNameIgnoreCase(normalizedName).orElseGet(() -> {
				Skill newSkill= new Skill();
				newSkill.setName(normalizedName);
				return skillRepository.save(newSkill);});
			skills.add(skill);
		}
		candidate.setSkills(skills);
		return candidateRepository.save(candidate);
	}
	@Transactional
	public Candidate saveParsedResume(String name,String resumeFileName,String rawText,ResumeContactInfo contactInfo,Set<String>skillsNames, String cvCode) {
	
		Candidate candidate= new Candidate();
		candidate.setEmail(contactInfo.getEmail());
		candidate.setGithubUrl(contactInfo.getGithubUrl());
		candidate.setLinkedinUrl(contactInfo.getLinkedinUrl());
		candidate.setName(name);
		candidate.setPhone(contactInfo.getPhone());
		candidate.setRawText(rawText);
		String fileName = CleanText.oneLine(resumeFileName);
		candidate.setResumeFileName(fileName.substring(0, Math.min(fileName.length(), 255)));
		candidate.setCvCodeHash(SecretCodes.hash(cvCode));
		
		return saveCandidate(candidate, skillsNames);
		
}
	@Transactional(readOnly = true)
	public List<CandidateSearchResponse> searchCandidatesByName(String name) {

	    return candidateRepository.findByNameContainingIgnoreCase(name)
	            .stream()
	            .map(candidate -> mapToSearchResponse(candidate))
	            .toList();
	}
	@Transactional(readOnly = true)
	public List<CandidateSearchResponse> searchCandidatesBySkill(String skillName) {

	    return candidateRepository
	            .findDistinctBySkills_NameContainingIgnoreCase(skillName)
	            .stream()
	            .map(candidate -> mapToSearchResponse(candidate))
	            .toList();
	}
	@Transactional(readOnly = true)
	public List<CandidateSearchResponse> searchCandidateByJobAndMinScore(
	        Long jobId, double minScore) {

	    return matchRepository
	            .findByJobPosting_IdAndMatchScoreGreaterThanEqual(jobId, minScore)
	            .stream()
	            .map(matchResult -> matchResult.getCandidate())
	            .distinct()
	            .map(candidate -> mapToSearchResponse(candidate))
	            .toList();
	}
	
	public Page<CandidateSearchResponse> searchCandidateByJobAndMinScore(
	        Long jobId,
	        double minScore,
	        Pageable pageable) {

	    return matchRepository
	            .findByJobPosting_IdAndMatchScoreGreaterThanEqual(
	                    jobId, minScore, pageable)
	            .map(matchResult -> mapToSearchResponse(
	                    matchResult.getCandidate()));
	}
	private CandidateSearchResponse mapToSearchResponse(Candidate candidate) {

	    Set<String> skillNames = candidate.getSkills()
	            .stream()
	            .map(skill -> skill.getName())
	            .collect(java.util.stream.Collectors.toSet());

	    return new CandidateSearchResponse(
	            candidate.getId(),
	            candidate.getName(),
	            candidate.getEmail(),
	            candidate.getPhone(),
	            skillNames
	    );
	}
	    
	   public Page<CandidateSearchResponse> getAllCandidates(
	            Pageable pageable) {

	        return candidateRepository.findAll(pageable)
	                .map(candidate -> mapToSearchResponse(candidate));
	}
	
}
