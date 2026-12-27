package com.example.resumeats.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.resumeats.Entity.JobPosting;
import com.example.resumeats.config.RequestGuard;
import com.example.resumeats.exception.GlobalExceptionHandler;
import com.example.resumeats.service.CandidateService;
import com.example.resumeats.service.JobPostingService;
import com.example.resumeats.service.PdfTextExtractionService;
import com.example.resumeats.service.UploadRateLimiter;

class InputValidationTests {

	private final JobPostingService jobs = mock(JobPostingService.class);
	private final CandidateService candidates = mock(CandidateService.class);
	private final MockMvc mvc = MockMvcBuilders
			.standaloneSetup(new JobPostingController(jobs, null, null, null),
					new ResumeController(new PdfTextExtractionService(), null, null, candidates, new UploadRateLimiter(4)),
					new MatchResultController(null))
			.setControllerAdvice(new GlobalExceptionHandler()).addFilters(new RequestGuard()).build();

	private ResultActions postJob(String json) throws Exception {
		return mvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private static String job(String title, String description, String skills) {
		return "{\"title\":\"" + title + "\",\"description\":\"" + description + "\",\"requiredSkillNames\":" + skills + "}";
	}

	@Test
	void refusesJobsThatBreakALimit() throws Exception {
		String many = IntStream.range(0, 501).mapToObj(i -> "\"s" + i + "\"").collect(Collectors.joining(",", "[", "]"));
		String java = "[\"Java\"]";
		for (String json : new String[] { "{}", "{\"title\":null,\"requiredSkillNames\":null}", job(" ", "", java),
				job("\\u0000", "", java), job("a".repeat(256), "", java), job("T", "a".repeat(10_001), java),
				job("T", "", "[]"), job("T", "", "[null]"), job("T", "", "[\" \"]"),
				job("T", "", "[\"" + "a".repeat(101) + "\"]"), job("T", "", many) }) {
			postJob(json).andExpect(status().isBadRequest());
		}
		verifyNoInteractions(jobs);
	}

	@Test
	void keepsHarmlessCharactersAndRemovesInvisibleOnes() throws Exception {
		when(jobs.saveJobPosting(any(), any())).thenAnswer(call -> call.getArgument(0));
		postJob(job("  Chef\\u0000\\n <b>O'Brien</b> \\u202E& Söhne ", "", "[\"First\\taid\"]")).andExpect(status().isCreated());

		ArgumentCaptor<JobPosting> saved = ArgumentCaptor.forClass(JobPosting.class);
		verify(jobs).saveJobPosting(saved.capture(), eq(Set.of("First aid")));
		assertThat(saved.getValue().getTitle()).isEqualTo("Chef <b>O'Brien</b> & Söhne");
	}

	@Test
	void refusesVeryLargeRequests() throws Exception {
		postJob(job("T", "a".repeat(1024 * 1024), "[\"Java\"]")).andExpect(status().isContentTooLarge());
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "  ", "\u0000\n" })
	void refusesUploadsWithoutAName(String name) throws Exception {
		upload(name).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Name is required"));
	}

	@Test
	void refusesLongNamesAndFilesThatAreNotPdfs() throws Exception {
		upload("a".repeat(121)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Name is too long"));
		upload("Zoë O'Brien").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("File is not a PDF"));
		verifyNoInteractions(candidates);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/resumes", "/api/resumes/extract-contact-info", "/api/resumes/analyze-and-save" })
	void refusesMoreUploadsThanTheLimit(String address) throws Exception {
		// Files that are refused count too, because reading them also takes work
		for (int i = 0; i < 4; i++) {
			mvc.perform(uploadFrom("203.0.113.1", address)).andExpect(status().isBadRequest());
		}
		mvc.perform(uploadFrom("203.0.113.1", address)).andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"))
				.andExpect(jsonPath("$.error").value("Too many CVs uploaded"));
		mvc.perform(uploadFrom("203.0.113.2", address)).andExpect(status().isBadRequest());
	}

	private static RequestBuilder uploadFrom(String visitor, String address) {
		return multipart(address).file(new MockMultipartFile("file", "cv.pdf", "application/pdf", "<script>".getBytes()))
				.param("name", "Test").with(request -> {
					request.setRemoteAddr(visitor);
					return request;
				});
	}

	private ResultActions upload(String name) throws Exception {
		return mvc.perform(multipart("/api/resumes/analyze-and-save")
				.file(new MockMultipartFile("file", "cv.pdf", "application/pdf", "<script>".getBytes())).param("name", name));
	}

	@Test
	void doesNotRepeatAWrongValueAndTellsBrowsersToTreatItAsData() throws Exception {
		mvc.perform(post("/api/matches/candidates/{id}/jobs/1", "<script>")).andExpect(status().isBadRequest())
				.andExpect(content().json("{\"error\":\"Value is not valid\"}"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("Cache-Control", "no-store"));
	}
}
