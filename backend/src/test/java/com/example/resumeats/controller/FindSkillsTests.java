package com.example.resumeats.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.resumeats.dto.FoundSkill;
import com.example.resumeats.exception.GlobalExceptionHandler;
import com.example.resumeats.exception.SkillServiceUnavailableException;
import com.example.resumeats.service.ResumeSkillsExtractionService;
import com.example.resumeats.service.SkillServiceClient;

class FindSkillsTests {

	private final SkillServiceClient service = mock(SkillServiceClient.class);
	private final MockMvc mvc = MockMvcBuilders
			.standaloneSetup(new JobPostingController(null, null, null, new ResumeSkillsExtractionService(service)))
			.setControllerAdvice(new GlobalExceptionHandler())
			.build();

	private ResultActions findSkills(String text) throws Exception {
		return mvc.perform(post("/api/jobs/find-skills").contentType(MediaType.APPLICATION_JSON)
				.content("{\"text\":\"" + text + "\"}"));
	}

	@Test
	void returnsTheSkillsOfAnOffer() throws Exception {
		when(service.findSkills("Teamwork")).thenReturn(List.of(new FoundSkill("work in teams", Set.of("Teamwork"))));
		findSkills("Teamwork").andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("work in teams"))
				.andExpect(jsonPath("$[0].words[0]").value("Teamwork"));
	}

	@Test
	void answers503WhenTheServiceIsDown() throws Exception {
		when(service.findSkills(any())).thenThrow(new SkillServiceUnavailableException(null));
		findSkills("Java").andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.error").value("Skill service is not available"));
	}

	@Test
	void refusesEmptyAndVeryLongTexts() throws Exception {
		findSkills(" ").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("Job offer text cannot be empty"));
		findSkills("a".repeat(100_001)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("Text is too long"));
		verifyNoInteractions(service);
	}
}
