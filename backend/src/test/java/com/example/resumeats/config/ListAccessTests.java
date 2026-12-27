package com.example.resumeats.config;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.example.resumeats.controller.CandidateController;
import com.example.resumeats.controller.JobPostingController;
import com.example.resumeats.controller.MatchResultController;
import com.example.resumeats.service.CandidateService;
import com.example.resumeats.service.JobPostingService;
import com.example.resumeats.service.MatchScoringService;

class ListAccessTests {

	@Configuration
	@EnableWebMvc
	@Import(ListAccess.class)
	static class App {

		final CandidateService candidates = mock(CandidateService.class);
		final JobPostingService jobs = mock(JobPostingService.class);
		final MatchScoringService matches = mock(MatchScoringService.class);

		@Bean
		CandidateController candidateController() {
			return new CandidateController(candidates);
		}

		@Bean
		JobPostingController jobPostingController() {
			return new JobPostingController(jobs, null, null, null);
		}

		@Bean
		MatchResultController matchResultController() {
			return new MatchResultController(matches);
		}
	}

	private static AnnotationConfigWebApplicationContext start(String enabled) {
		MockEnvironment environment = new MockEnvironment();
		if (enabled != null) {
			environment.setProperty("lists.enabled", enabled);
		}
		AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
		context.setEnvironment(environment);
		context.setServletContext(new MockServletContext());
		context.register(App.class);
		context.refresh();
		return context;
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/candidates/page", "/api/candidates/search?name=a",
			"/api/candidates/search/skill?skillName=a", "/api/candidates/search/by-job?jobId=1&minScore=0",
			"/api/candidates/search/by-job/page?jobId=1&minScore=0", "/api/matches/jobs/1/ranking",
			"/api/jobs/page?title=a" })
	void hidesEveryListUnlessItIsTurnedOn(String address) throws Exception {
		AnnotationConfigWebApplicationContext context = start(null);
		MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();

		mvc.perform(get(address)).andExpect(status().isNotFound());
		mvc.perform(head(address)).andExpect(status().isNotFound());

		App app = context.getBean(App.class);
		verifyNoInteractions(app.candidates, app.jobs, app.matches);

		MockMvc open = MockMvcBuilders.webAppContextSetup(start("true")).build();
		open.perform(get(address)).andExpect(status().isOk());
	}

	@Test
	void keepsWhatTheSiteUses() throws Exception {
		MockMvc mvc = MockMvcBuilders.webAppContextSetup(start(null)).build();

		mvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Nurse\",\"requiredSkillNames\":[\"First aid\"]}"))
				.andExpect(status().isCreated());
		mvc.perform(post("/api/matches/candidates/1/jobs/1")).andExpect(status().isOk());
	}
}
