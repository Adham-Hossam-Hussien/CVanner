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
import com.example.resumeats.service.CleanText;
import com.example.resumeats.service.PdfTextExtractionService;
import com.example.resumeats.service.ResumeParserService;
import com.example.resumeats.service.ResumeSkillsExtractionService;
import com.example.resumeats.service.SecretCodes;
import com.example.resumeats.service.UploadRateLimiter;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {
	
	private final PdfTextExtractionService pdfService;
	private final ResumeParserService parserService;
	private final ResumeSkillsExtractionService skillsExtractionService;
	private final CandidateService candidateService;
	private final UploadRateLimiter uploadRateLimiter;

	public ResumeController(PdfTextExtractionService pdfService , ResumeParserService parserService, ResumeSkillsExtractionService skillsExtractionService,CandidateService candidateService,
			UploadRateLimiter uploadRateLimiter) {
		this.pdfService = pdfService;
		this.parserService=parserService;
		this.skillsExtractionService=skillsExtractionService;
		this.candidateService = candidateService;
		this.uploadRateLimiter = uploadRateLimiter;
	}
	
	@PostMapping
	public ResponseEntity<String> extractText (@RequestParam("file") MultipartFile file, HttpServletRequest visitor)throws IOException{
		uploadRateLimiter.count(visitor.getRemoteAddr());
		String extractedText = pdfService.extractText(file);
		return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(extractedText);
		
	}
	@PostMapping("/extract-contact-info")
	public ResponseEntity<ResumeContactInfo> extractContactInfo (@RequestParam("file") MultipartFile file, HttpServletRequest visitor)throws IOException{
		uploadRateLimiter.count(visitor.getRemoteAddr());
		String extractedText = pdfService.extractText(file);
		ResumeContactInfo contactInfo = parserService.extractContactInfo(extractedText);
		return ResponseEntity.ok(contactInfo);
	}
	@PostMapping("/analyze-and-save")
	public ResponseEntity<ResumeAnalysisResponse> analyzeResume(
			@RequestParam("file") MultipartFile file,
			@RequestParam("name") String name,
			HttpServletRequest visitor)
			throws IOException{
		uploadRateLimiter.count(visitor.getRemoteAddr());
		String cleanName = CleanText.oneLine(name);
		if (cleanName.isEmpty()) {
			throw new IllegalArgumentException("Name is required");
		}
		if (cleanName.length() > 120) {
			throw new IllegalArgumentException("Name is too long");
		}
		// Extract text from PDF
		String extractedText=pdfService.extractText(file);
		// Extract Contact Info From PDF
		ResumeContactInfo contactInfo = parserService.extractContactInfo(extractedText);
		// Extract Skills
		Set<String> skillExtraction = skillsExtractionService.extractSkills(extractedText);
		
		// Only the visitor who gets this code can check this CV
		String cvCode = SecretCodes.create();
		Candidate savedCandidate = candidateService.saveParsedResume(cleanName,file.getOriginalFilename(), extractedText, contactInfo, skillExtraction, cvCode);
		
		ResumeAnalysisResponse analysisResponse = new ResumeAnalysisResponse();
		analysisResponse.setContactInfo(contactInfo);
		analysisResponse.setSkills(skillExtraction);
		analysisResponse.setCandidateName(savedCandidate.getName());
		analysisResponse.setCandidateId(savedCandidate.getId());
		analysisResponse.setCvCode(cvCode);
		
		return ResponseEntity.status(HttpStatus.CREATED).body(analysisResponse);
		
		
	}
	
}
