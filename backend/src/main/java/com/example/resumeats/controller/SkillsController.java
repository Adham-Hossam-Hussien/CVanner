package com.example.resumeats.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.resumeats.service.ResumeSkillsExtractionService;

@RestController
@RequestMapping("/api/skills")
public class SkillsController {

	@Autowired
	private ResumeSkillsExtractionService extractionService;
	
	@GetMapping("/all")
	public List<String> getAllSkills(){
		return extractionService.getKnownSkills();
	}
}
