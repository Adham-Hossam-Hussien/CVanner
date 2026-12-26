package com.example.resumeats.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "match_results",
uniqueConstraints = {@UniqueConstraint(name = "uk_candidate_job",
columnNames = {"candidate_id", "job_id"})
})

public class MatchResult {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name="candidate_id", nullable = false)
	private Candidate candidate;
	
	 @ManyToOne(fetch = FetchType.LAZY)
	 @JoinColumn(name = "job_id", nullable = false)
	 private JobPosting jobPosting;
	 
	 @Column(nullable = false)
	 private double matchScore;

	    @Column(nullable = false)
	    private int matchedSkillsCount;

	    @Column(nullable = false)
	    private int requiredSkillsCount;

	    @Column(name = "delete_code_hash", length = 64)
	    private String deleteCodeHash;
	    
		public String getDeleteCodeHash() {
			return deleteCodeHash;
		}

		public void setDeleteCodeHash(String deleteCodeHash) {
			this.deleteCodeHash = deleteCodeHash;
		}

		public Long getId() {
			return id;
		}

		public void setId(Long id) {
			this.id = id;
		}

		public Candidate getCandidate() {
			return candidate;
		}

		public void setCandidate(Candidate candidate) {
			this.candidate = candidate;
		}

		public JobPosting getJobPosting() {
			return jobPosting;
		}

		public void setJobPosting(JobPosting jobPosting) {
			this.jobPosting = jobPosting;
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
