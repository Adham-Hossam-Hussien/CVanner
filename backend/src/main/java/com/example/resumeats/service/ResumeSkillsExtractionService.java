package com.example.resumeats.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class ResumeSkillsExtractionService {

	 public static List<String> getKnownSkills() {
		return KNOWN_SKILLS;
	}

	private static final List<String> KNOWN_SKILLS = List.of(
	            "Java",
	            "Spring Boot",
	            "Spring Framework",
	            "Spring Data JPA",
	            "JPA",
	            "Hibernate",
	            "MySQL",
	            "PostgreSQL",
	            "MongoDB",
	            "Redis",
	            "Docker",
	            "Kubernetes",
	            "Maven",
	            "Gradle",
	            "JUnit",
	            "Mockito",
	            "REST API",
	            "Microservices",
	            "Git",
	            "Python",
	            "JavaScript",
	            "TypeScript",
	            "HTML",
	            "CSS",
	            "React",
	            "Node.js"
	    );

	    public Set<String> extractSkills(String text) {

	        if (text == null || text.isBlank()) {
	            throw new IllegalArgumentException(
	                    "Resume text cannot be empty"
	            );
	        }

	        Set<String> extractedSkills = new LinkedHashSet<>();

	        String normalizedText = text.toLowerCase(Locale.ROOT);

	        for (String skill : KNOWN_SKILLS) {

	            String normalizedSkill = skill.toLowerCase(Locale.ROOT);

	            String regex = "(?<![a-z0-9])"
	                    + Pattern.quote(normalizedSkill)
	                    + "(?![a-z0-9])";

	            Pattern pattern = Pattern.compile(regex);

	            if (pattern.matcher(normalizedText).find()) {
	                extractedSkills.add(skill);
	            }
	        }

	        return extractedSkills;
	    }
	}

