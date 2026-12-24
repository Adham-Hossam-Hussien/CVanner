package com.example.resumeats.service;

import java.util.HashSet;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.resumeats.Entity.JobPosting;
import com.example.resumeats.Entity.Skill;
import com.example.resumeats.repository.JobPostingRepository;
import com.example.resumeats.repository.SkillRepository;

@Service
public class JobPostingService {

	private final JobPostingRepository jobPostingRepositry;
	private final SkillRepository skillRepository;
	public JobPostingService(JobPostingRepository jobPostingRepositry, SkillRepository skillRepository) {
		this.jobPostingRepositry = jobPostingRepositry;
		this.skillRepository = skillRepository;
	}
	@Transactional
	public JobPosting saveJobPosting (JobPosting jobPosting, Set<String> skillNames) {
		
		Set<Skill> requiredSkills = new HashSet<>();
		
		for(String skillName : skillNames) {
			 if (skillName == null || skillName.isBlank()) {
	                continue;
			 }
			 String normalizedName = skillName.trim();
			 
			 Skill skill = skillRepository.findByNameIgnoreCase(normalizedName).orElseGet(() -> {
                 Skill newSkill = new Skill();
                 newSkill.setName(normalizedName);
                 return skillRepository.save(newSkill);
			 });
			 requiredSkills.add(skill);
		}
		jobPosting.setRequiredSkills(requiredSkills);
		
		return jobPostingRepositry.save(jobPosting);
	}
	@Transactional(readOnly = true)
	   public Page<JobPosting> findByJobTitle(String title , Pageable pageable){
		   
		   return jobPostingRepositry.findByTitleContainingIgnoreCase(title, pageable);
			
		}
	}
	

