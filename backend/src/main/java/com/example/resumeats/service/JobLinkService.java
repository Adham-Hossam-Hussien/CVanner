package com.example.resumeats.service;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

// Turns a link to a job offer into the offer's text.
// The frontend explains each of these messages, so keep them in step with src/api.js.
@Service
public class JobLinkService {

	static final String INVALID = "Job link is not valid";
	static final String REFUSED = "Job site refused the visit";
	static final String UNREADABLE = "Job link could not be opened";
	static final String NO_OFFER = "No job offer found at this link";

	private static final int MAX_LINK_LENGTH = 2048;

	private final WebPageReader pageReader;
	private final JobOfferTextExtractor textExtractor;

	public JobLinkService(WebPageReader pageReader, JobOfferTextExtractor textExtractor) {
		this.pageReader = pageReader;
		this.textExtractor = textExtractor;
	}

	public String readOffer(String link) {
		URI uri = parse(link);
		Document page;
		try {
			page = pageReader.read(uri);
		} catch (WebPageReader.RefusedException e) {
			throw new IllegalArgumentException(REFUSED, e);
		} catch (IOException e) {
			throw new IllegalArgumentException(UNREADABLE, e);
		}
		return textExtractor.extract(page)
				.orElseThrow(() -> new IllegalArgumentException(NO_OFFER));
	}

	private static URI parse(String link) {
		if (link == null || link.isBlank() || link.length() > MAX_LINK_LENGTH) {
			throw new IllegalArgumentException(INVALID);
		}
		try {
			URI uri = new URI(link.trim());
			if (!WebPageReader.isWebAddress(uri)) {
				throw new IllegalArgumentException(INVALID);
			}
			return uri;
		} catch (URISyntaxException e) {
			throw new IllegalArgumentException(INVALID, e);
		}
	}
}
