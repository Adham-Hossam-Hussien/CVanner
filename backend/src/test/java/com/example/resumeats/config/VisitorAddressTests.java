package com.example.resumeats.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class VisitorAddressTests {

	private static final String VISITOR = "203.0.113.1";
	private static final String VERCEL = "198.51.100.9";

	private static String addressFor(String secret, String... headers) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRemoteAddr("100.64.0.2");
		for (int i = 0; i < headers.length; i += 2) {
			request.addHeader(headers[i], headers[i + 1]);
		}
		MockFilterChain chain = new MockFilterChain();
		new VisitorAddress(secret).doFilter(request, new MockHttpServletResponse(), chain);
		return chain.getRequest().getRemoteAddr();
	}

	@Test
	void believesTheSiteWhenItSendsTheSecret() throws Exception {
		assertThat(addressFor("s3cret", "X-Origin-Secret", "s3cret", "X-Vercel-Forwarded-For", VISITOR,
				"X-Forwarded-For", VERCEL, "X-Real-IP", VERCEL)).isEqualTo(VISITOR);
		assertThat(addressFor("s3cret", "X-Origin-Secret", "s3cret", "X-Forwarded-For", VISITOR + ", " + VERCEL,
				"X-Real-IP", VERCEL)).isEqualTo(VISITOR);
	}

	@Test
	void ignoresMadeUpAddressesWithoutTheSecret() throws Exception {
		assertThat(addressFor("s3cret", "X-Vercel-Forwarded-For", "192.0.2.7", "X-Forwarded-For", "192.0.2.7",
				"X-Real-IP", VISITOR)).isEqualTo(VISITOR);
		assertThat(addressFor("s3cret", "X-Origin-Secret", "guess", "X-Vercel-Forwarded-For", "192.0.2.7",
				"X-Real-IP", VISITOR)).isEqualTo(VISITOR);
		// No secret set yet: an empty one must not open the door
		assertThat(addressFor("", "X-Origin-Secret", "", "X-Vercel-Forwarded-For", "192.0.2.7",
				"X-Real-IP", VISITOR)).isEqualTo(VISITOR);
	}

	@Test
	void usesTheConnectionWhenNoHeaderSaysMore() throws Exception {
		assertThat(addressFor("s3cret")).isEqualTo("100.64.0.2");
	}
}
