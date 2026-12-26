package com.example.resumeats.dto;

public class MatchResultResponse {


    private Long id;
    private Long candidateId;
    private Long jobId;

    private double matchScore;

    private int matchedSkillsCount;
    private int requiredSkillsCount;
    
    private String deleteCode;

    public String getDeleteCode() {
		return deleteCode;
	}

	public void setDeleteCode(String deleteCode) {
		this.deleteCode = deleteCode;
	}

	public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(Long candidateId) {
        this.candidateId = candidateId;
    }

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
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
