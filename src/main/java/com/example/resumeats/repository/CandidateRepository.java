package com.example.resumeats.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.resumeats.Entity.Candidate;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

	Optional<Candidate> findByEmailIgnoreCase(String email);
	
	List<Candidate> findByNameContainingIgnoreCase(String name);
	
	List<Candidate> findDistinctBySkills_NameContainingIgnoreCase(String skillName);
	
	Page<Candidate> findAll (Pageable pageable);
}
