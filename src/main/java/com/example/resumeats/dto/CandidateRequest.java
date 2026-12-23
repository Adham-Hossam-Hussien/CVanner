package com.example.resumeats.dto;

import java.util.HashSet;
import java.util.Set;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class CandidateRequest {
		@NotBlank(message = "Name is required")
		@Size(max = 120)
		private String name;
		@NotBlank(message = "Email is required")
		@Email(message = "Invalid email format")
	    private String email;
	    private String phone;
	    private String githubUrl;
	    private String linkedinUrl;
	    @NotEmpty(message = "At least one skill is required")
	    private Set<String> skillNames = new HashSet<>();

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getEmail() {
			return email;
		}

		public void setEmail(String email) {
			this.email = email;
		}

		public String getPhone() {
			return phone;
		}

		public void setPhone(String phone) {
			this.phone = phone;
		}

		public String getGithubUrl() {
			return githubUrl;
		}

		public void setGithubUrl(String githubUrl) {
			this.githubUrl = githubUrl;
		}

		public String getLinkedinUrl() {
			return linkedinUrl;
		}

		public void setLinkedinUrl(String linkedinUrl) {
			this.linkedinUrl = linkedinUrl;
		}

		public Set<String> getSkillNames() {
			return skillNames;
		}

		public void setSkillNames(Set<String> skillNames) {
			this.skillNames = skillNames;
		}
	    
	    
}
