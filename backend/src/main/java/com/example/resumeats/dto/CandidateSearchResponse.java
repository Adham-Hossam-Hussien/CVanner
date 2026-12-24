package com.example.resumeats.dto;

import java.util.Set;

public class CandidateSearchResponse {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private Set<String> skills;

    public CandidateSearchResponse(Long id, String name, String email,
            String phone, Set<String> skills) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.skills = skills;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public Set<String> getSkills() {
        return skills;
    }
}