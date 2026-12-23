package com.example.resumeats.controller;

import java.io.IOException;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.resumeats.Entity.Candidate;
import com.example.resumeats.dto.ResumeAnalysisResponse;
import com.example.resumeats.dto.ResumeContactInfo;
import com.example.resumeats.service.CandidateService;
import com.example.resumeats.service.PdfTextExtractionService;
import com.example.resumeats.service.ResumeParserService;
import com.example.resumeats.service.ResumeSkillsExtractionService;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {
	
	private final PdfTextExtractionService pdfService;
	private final ResumeParserService parserService;
	private final ResumeSkillsExtractionService skillsExtractionService;
	private final CandidateService candidateService;

	public ResumeController(PdfTextExtractionService pdfService , ResumeParserService parserService, ResumeSkillsExtractionService skillsExtractionService,CandidateService candidateService) {
		this.pdfService = pdfService;
		this.parserService=parserService;
		this.skillsExtractionService=skillsExtractionService;
		this.candidateService = candidateService;
	}
	
	@PostMapping
	public ResponseEntity<String> extractText (@RequestParam("file") MultipartFile file)throws IOException{
		String extractedText = pdfService.extractText(file);
		return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(extractedText);
		
	}
	@PostMapping("/extract-contact-info")
	public ResponseEntity<ResumeContactInfo> extractContactInfo (@RequestParam("file") MultipartFile file)throws IOException{
		String extractedText = pdfService.extractText(file);
		ResumeContactInfo contactInfo = parserService.extractContactInfo(extractedText);
		return ResponseEntity.ok(contactInfo);
	}
	@PostMapping("/analyze-and-save")
	public ResponseEntity<ResumeAnalysisResponse> analyzeResume(
			@RequestParam("file") MultipartFile file,
			@RequestParam("name") String name)
			throws IOException{
		// Extract text from PDF
		String extractedText=pdfService.extractText(file);
		// Extract Contact Info From PDF
		ResumeContactInfo contactInfo = parserService.extractContactInfo(extractedText);
		// Extract Skills
		Set<String> skillExtraction = skillsExtractionService.extractSkills(extractedText);
		
		Candidate savedCandidate = candidateService.saveParsedResume(name,file.getOriginalFilename(), extractedText, contactInfo, skillExtraction);
		
		ResumeAnalysisResponse analysisResponse = new ResumeAnalysisResponse();
		analysisResponse.setContactInfo(contactInfo);
		analysisResponse.setSkills(skillExtraction);
		analysisResponse.setCandidateName(savedCandidate.getName());
		analysisResponse.setCandidateId(savedCandidate.getId());
		
		return ResponseEntity.status(HttpStatus.CREATED).body(analysisResponse);
		
		
	}
	
}
