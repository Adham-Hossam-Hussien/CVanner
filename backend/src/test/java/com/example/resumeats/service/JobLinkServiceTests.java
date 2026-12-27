package com.example.resumeats.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.junit.jupiter.api.Test;

class JobLinkServiceTests {

	private final WebPageReader reader = mock(WebPageReader.class);
	private final JobLinkService service = new JobLinkService(reader, mock(JobOfferTextExtractor.class));

	@Test
	void saysWhetherTheSiteRefusedOrThePageFailed() throws IOException {
		when(reader.read(any())).thenThrow(new WebPageReader.RefusedException(429))
				.thenThrow(new IOException("Unexpected status 404"));

		assertThatThrownBy(() -> service.readOffer("https://example.com/job")).hasMessage(JobLinkService.REFUSED);
		assertThatThrownBy(() -> service.readOffer("https://example.com/job")).hasMessage(JobLinkService.UNREADABLE);
	}
}
