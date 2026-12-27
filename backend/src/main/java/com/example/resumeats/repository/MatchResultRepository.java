package com.example.resumeats.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.resumeats.Entity.MatchResult;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long>{

    Optional<MatchResult> findByCandidate_IdAndJobPosting_Id(
            Long candidateId,
            Long jobId
    );
    
    List<MatchResult> findByJobPosting_IdOrderByMatchScoreDescMatchedSkillsCountDesc(
            Long jobId);
    
    List<MatchResult> findByJobPosting_IdAndMatchScoreGreaterThanEqual(
            Long jobId,
            double minScore
    );
    
    Page<MatchResult> findByJobPosting_IdAndMatchScoreGreaterThanEqual( Long jobId,
            double minScore, Pageable pageable);

    List<MatchResult> findByCandidate_Id(Long candidateId);

    long countByCandidate_Id(Long candidateId);

    long countByJobPosting_Id(Long jobId);
}
