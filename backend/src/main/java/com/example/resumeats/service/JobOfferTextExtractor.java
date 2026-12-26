package com.example.resumeats.service;

import java.util.Optional;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeVisitor;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Finds the job offer in a web page. Many job sites describe the offer in a schema.org JobPosting
 * for search engines, which has no menus or similar jobs in it. Otherwise the page's main text is used.
 * The first line is the job title, because the frontend uses it as one.
 */
@Component
public class JobOfferTextExtractor {

	private static final int MIN_LENGTH = 200;
	private static final int MAX_LENGTH = 50_000;
	private static final String[] POSTING_TEXTS = { "description", "responsibilities", "qualifications",
			"experienceRequirements", "educationRequirements", "skills" };

	private final ObjectMapper objectMapper;

	public JobOfferTextExtractor(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public Optional<String> extract(Document page) {
		return fromJobPosting(page).or(() -> fromMainText(page))
				.map(text -> text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text);
	}

	private Optional<String> fromJobPosting(Document page) {
		for (Element script : page.select("script[type=application/ld+json]")) {
			JsonNode posting;
			try {
				posting = findJobPosting(objectMapper.readTree(script.data()));
			} catch (JacksonException e) {
				continue;
			}
			if (posting == null) {
				continue;
			}
			StringBuilder body = new StringBuilder();
			for (String name : POSTING_TEXTS) {
				String text = textOf(posting.path(name));
				if (!text.isBlank() && body.indexOf(text) < 0) {
					body.append(text).append("\n\n");
				}
			}
			if (body.length() >= MIN_LENGTH) {
				return Optional.of(withTitle(textOf(posting.path("title")), body.toString()));
			}
		}
		return Optional.empty();
	}

	// The posting can be the whole script, one of a list, or inside "@graph"
	private static JsonNode findJobPosting(JsonNode node) {
		if (node.isObject()) {
			JsonNode type = node.path("@type");
			if (isJobPosting(type)) {
				return node;
			}
			for (JsonNode one : type) {
				if (isJobPosting(one)) {
					return node;
				}
			}
			return findJobPosting(node.path("@graph"));
		}
		for (JsonNode one : node) {
			JsonNode found = findJobPosting(one);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private static boolean isJobPosting(JsonNode type) {
		return type.isString() && type.stringValue().endsWith("JobPosting");
	}

	private static String textOf(JsonNode node) {
		if (node.isString()) {
			String value = node.stringValue();
			Element body = Jsoup.parseBodyFragment(value).body();
			// Some sites escape the HTML twice
			if (body.childrenSize() == 0 && body.text().matches("(?s).*</?(p|br|li|ul|div|strong)\\b.*")) {
				body = Jsoup.parseBodyFragment(body.wholeText()).body();
			}
			// Text without any HTML already has its own line breaks
			return body.childrenSize() == 0 ? tidy(body.wholeText()) : linesOf(body);
		}
		if (node.isArray()) {
			StringBuilder all = new StringBuilder();
			for (JsonNode one : node) {
				all.append(textOf(one)).append('\n');
			}
			return tidy(all.toString());
		}
		return "";
	}

	private static Optional<String> fromMainText(Document page) {
		Element heading = page.selectFirst("h1");
		String title = heading != null && heading.hasText() ? heading.text() : page.title();

		page.select("script, style, noscript, template, svg, nav, header, footer, aside, form, button, "
				+ "iframe, [hidden], [aria-hidden=true]").remove();
		Element main = page.selectFirst("main, [role=main], article");
		String text = main == null ? "" : linesOf(main);
		if (text.length() < MIN_LENGTH) {
			text = linesOf(page.body());
		}
		return text.length() < MIN_LENGTH ? Optional.empty() : Optional.of(withTitle(title, text));
	}

	private static String withTitle(String title, String body) {
		String line = title.replaceAll("\\s+", " ").trim();
		String text = tidy(body);
		return line.isEmpty() || text.startsWith(line) ? text : line + "\n\n" + text;
	}

	// Like Element.text(), but every block and <br> starts a new line
	private static String linesOf(Element root) {
		StringBuilder out = new StringBuilder();
		root.traverse(new NodeVisitor() {
			@Override
			public void head(Node node, int depth) {
				if (node instanceof TextNode text) {
					boolean preformatted = text.parent() instanceof Element parent && parent.normalName().equals("pre");
					out.append(preformatted ? text.getWholeText() : text.getWholeText().replaceAll("\\s+", " "));
				} else if (node.normalName().equals("br")) {
					out.append('\n');
				} else if (isBlock(node)) {
					endLine(out, 1);
				}
			}

			@Override
			public void tail(Node node, int depth) {
				if (isBlock(node)) {
					endLine(out, node.normalName().matches("p|h[1-6]|ul|ol") ? 2 : 1);
				}
			}
		});
		return tidy(out.toString());
	}

	// Makes sure the text ends with at least this many line breaks
	private static void endLine(StringBuilder out, int breaks) {
		int end = out.length();
		int found = 0;
		while (end > 0 && Character.isWhitespace(out.charAt(end - 1))) {
			end--;
			if (out.charAt(end) == '\n') {
				found++;
			}
		}
		out.append("\n".repeat(Math.max(0, breaks - found)));
	}

	private static boolean isBlock(Node node) {
		return node instanceof Element element && element.isBlock();
	}

	private static String tidy(String text) {
		return text.replace('\u00a0', ' ')
				.replaceAll("\\r\\n?", "\n")
				.replaceAll("[ \\t]+", " ")
				.replaceAll(" ?\\n ?", "\n")
				.replaceAll("\\n{3,}", "\n\n")
				.trim();
	}
}
