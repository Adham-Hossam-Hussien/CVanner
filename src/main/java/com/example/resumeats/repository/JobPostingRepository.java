package com.example.resumeats.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.resumeats.Entity.JobPosting;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
	
	Optional<JobPosting>findByTitleIgnoreCase(String title);

}
