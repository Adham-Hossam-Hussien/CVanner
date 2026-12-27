package com.example.resumeats.dto;

import java.util.HashSet;
import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class JobPostingRequest {

	@NotBlank(message = "Job title is required")
	@Size(max = 255, message = "Job title is too long")
	private String title;

    @Size(max = 10_000, message = "Job description is too long")
    private String description;

    @NotEmpty(message = "At least one skill is required")
    @Size(max = 500, message = "Too many skills")
    private Set<@NotBlank(message = "Skill name is empty") @Size(max = 100, message = "Skill name is too long") String> requiredSkillNames = new HashSet<>();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getRequiredSkillNames() {
        return requiredSkillNames;
    }

    public void setRequiredSkillNames(Set<String> requiredSkillNames) {
        this.requiredSkillNames = requiredSkillNames;
    }
}




