package com.example.resumeats.dto;

public class CandidateRankingResponse {
	private int rank;
	private Long candidateId;
	private String candidateName;
	private String email;
	private double matchScore;
	private int matchedSkillsCount;
	private int requiredSkillsCount;
	public int getRank() {
		return rank;
	}
	public void setRank(int rank) {
		this.rank = rank;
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
	public String getEmail() {
		return email;
	}
	public void setEmail(String email) {
		this.email = email;
	}
	public double getMatchScore() {
		return matchScore;
	}
	public void setMatchScore(double matchScore) {
		this.matchScore = matchScore;
	}
	public int getMatchedSkillsCount() {
		return matchedSkillsCount;
	}
	public void setMatchedSkillsCount(int matchedSkillsCount) {
		this.matchedSkillsCount = matchedSkillsCount;
	}
	public int getRequiredSkillsCount() {
		return requiredSkillsCount;
	}
	public void setRequiredSkillsCount(int requiredSkillsCount) {
		this.requiredSkillsCount = requiredSkillsCount;
	}
	
}
