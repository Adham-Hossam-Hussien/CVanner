package com.example.resumeats.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.resumeats.dto.FoundSkill;

// Finds the skills named in a CV or a job offer. The same rules read both, so their names can be compared.
@Service
public class ResumeSkillsExtractionService {

	// The Python service accepts no more than this
	static final int MAX_TEXT_LENGTH = 100_000;

	private final SkillServiceClient skillService;

	public ResumeSkillsExtractionService(SkillServiceClient skillService) {
		this.skillService = skillService;
	}

	public List<String> getKnownSkills() {
		return skillService.knownSkills();
	}

	public Set<String> extractSkills(String text) {
		if (text == null || text.isBlank()) {
			throw new IllegalArgumentException("Resume text cannot be empty");
		}
		return find(text).stream()
				.map(FoundSkill::name)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	public List<FoundSkill> findOfferSkills(String text) {
		if (text == null || text.isBlank()) {
			throw new IllegalArgumentException("Job offer text cannot be empty");
		}
		return find(text);
	}

	private List<FoundSkill> find(String text) {
		if (text.length() > MAX_TEXT_LENGTH) {
			throw new IllegalArgumentException("Text is too long");
		}
		return skillService.findSkills(text);
	}
}
