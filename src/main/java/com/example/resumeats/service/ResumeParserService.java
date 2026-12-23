package com.example.resumeats.service;

import java.util.regex.Pattern;
import java.util.regex.Matcher;
import org.springframework.stereotype.Service;

import com.example.resumeats.dto.ResumeContactInfo;

@Service
public class ResumeParserService {

	 private static final Pattern EMAIL_PATTERN =
	            Pattern.compile(
	                    "(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b"
	            );
	 
	  private static final Pattern PHONE_PATTERN =
	            Pattern.compile(
	                    "(?i)(?:phone|mobile|tel|telephone)\\s*[:：-]?\\s*(\\+?[0-9][0-9\\h().-]{6,}[0-9])"
	            );
	  
	  private static final Pattern GITHUB_PATTERN =
	            Pattern.compile(
	                    "(?i)(?:https?://)?(?:www\\.)?github\\.com/[A-Za-z0-9-]+/?"
	            );

	    private static final Pattern LINKEDIN_PATTERN =
	            Pattern.compile(
	                    "(?i)(?:https?://)?(?:www\\.)?linkedin\\.com/(?:in|pub)/[A-Za-z0-9_%.-]+/?"
	            );
	    
	    public ResumeContactInfo extractContactInfo(String text) {

	        if (text == null || text.isBlank()) {
	            throw new IllegalArgumentException(
	                    "Resume text cannot be empty"
	            );
	        }
	        
	        ResumeContactInfo contactInfo = new ResumeContactInfo();
	        
	        contactInfo.setEmail(
	        		findFirstMatch(text,EMAIL_PATTERN,0)
	        );
	        
	        contactInfo.setPhone(
	                findFirstMatch(text, PHONE_PATTERN, 1)
	        );

	        contactInfo.setGithubUrl(
	                findFirstMatch(text, GITHUB_PATTERN, 0)
	        );

	        contactInfo.setLinkedinUrl(
	                findFirstMatch(text, LINKEDIN_PATTERN, 0)
	        );

	        return contactInfo;
	    }
   
	    private String findFirstMatch (String text,Pattern pattern,int group) {
	    	Matcher matcher= pattern.matcher(text);
	    	
	    	if (matcher.find()) {
	            return matcher.group(group);
	        }

	        return null;
	    }
	
	    }


