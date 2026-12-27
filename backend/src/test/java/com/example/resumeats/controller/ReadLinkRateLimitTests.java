package com.example.resumeats.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.resumeats.exception.GlobalExceptionHandler;
import com.example.resumeats.service.JobLinkRateLimiter;
import com.example.resumeats.service.JobLinkService;

class ReadLinkRateLimitTests {

	private final JobLinkService links = mock(JobLinkService.class);
	private final MockMvc mvc = MockMvcBuilders
			.standaloneSetup(new JobPostingController(null, links, new JobLinkRateLimiter(2), null))
			.setControllerAdvice(new GlobalExceptionHandler())
			.build();

	private static MockHttpServletRequestBuilder readLink(String address) {
		return post("/api/jobs/read-link").contentType(MediaType.APPLICATION_JSON)
				.content("{\"url\":\"https://example.com/job\"}")
				// A made-up forwarded address must not give a visitor a fresh count
				.header("X-Forwarded-For", "198.51.100." + System.nanoTime() % 250)
				.with(request -> {
					request.setRemoteAddr(address);
					return request;
				});
	}

	@Test
	void answers429WithoutOpeningTheLink() throws Exception {
		when(links.readOffer(any())).thenReturn("Java developer");
		mvc.perform(readLink("203.0.113.1")).andExpect(status().isOk());
		mvc.perform(readLink("203.0.113.1")).andExpect(status().isOk());

		mvc.perform(readLink("203.0.113.1")).andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"))
				.andExpect(jsonPath("$.error").value("Too many job links opened"));

		verify(links, times(2)).readOffer(any());
		mvc.perform(readLink("203.0.113.2")).andExpect(status().isOk());
	}
}
