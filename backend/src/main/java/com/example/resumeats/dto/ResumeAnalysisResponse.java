package com.example.resumeats.dto;

import java.util.Set;

public class ResumeAnalysisResponse {
	
	private ResumeContactInfo contactInfo;
	private Set<String> skills;
	private Long candidateId;
	private String candidateName;
	private String cvCode;
	
	
	public String getCvCode() {
		return cvCode;
	}
	public void setCvCode(String cvCode) {
		this.cvCode = cvCode;
	}
	public Long getCandidateId() {
		return candidateId;
	}
	public void setCandidateId(Long candidateId) {
		this.candidateId = candidateId;
	}
	public String getCandidateName() {
		return candidateName;
	}
	public void setCandidateName(String candidateName) {
		this.candidateName = candidateName;
	}
	public ResumeContactInfo getContactInfo() {
		return contactInfo;
	}
	public void setContactInfo(ResumeContactInfo contactInfo) {
		this.contactInfo = contactInfo;
	}
	public Set<String> getSkills() {
		return skills;
	}
	public void setSkills(Set<String> skills) {
		this.skills = skills;
	}
	
	
}
