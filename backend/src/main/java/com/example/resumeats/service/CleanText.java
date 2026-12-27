package com.example.resumeats.service;

import java.text.Normalizer;

/**
 * Tidies short texts that visitors type, such as a name. Characters like < and ' stay as they are:
 * queries never contain visitor text and the site shows it as plain text, so they do no harm.
 */
public final class CleanText {

	private CleanText() {
	}

	/** One line without invisible control characters. Empty when nothing is left. */
	public static String oneLine(String text) {
		if (text == null) {
			return "";
		}
		return Normalizer.normalize(text, Normalizer.Form.NFC)
				// These can make a text read in a different order than it is written
				.replaceAll("[\\u202A-\\u202E\\u2066-\\u2069]", "")
				.replaceAll("[\\p{Cc}\\s]+", " ")
				.strip();
	}
}
