package com.example.resumeats.exception;

public class SkillServiceUnavailableException extends RuntimeException {

	public SkillServiceUnavailableException(Throwable cause) {
		super("Skill service is not available", cause);
	}
}
