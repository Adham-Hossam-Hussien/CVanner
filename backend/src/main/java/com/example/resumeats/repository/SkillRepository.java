package com.example.resumeats.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.resumeats.Entity.Skill;

public interface SkillRepository extends JpaRepository<Skill, Long> {

	Optional<Skill> findByNameIgnoreCase(String name);
}
