package com.example.resumeats.dto;

import java.util.HashSet;
import java.util.Set;

public class JobPostingRequest {

	private String title;

    private String description;

    private Set<String> requiredSkillNames = new HashSet<>();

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




