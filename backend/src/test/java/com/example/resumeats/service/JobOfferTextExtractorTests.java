package com.example.resumeats.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class JobOfferTextExtractorTests {

	private static final String LONG = "We build a booking service used by several universities. ".repeat(5);

	private final JobOfferTextExtractor extractor = new JobOfferTextExtractor(JsonMapper.builder().build());

	private String extract(String html) {
		return extractor.extract(Jsoup.parse(html)).orElse(null);
	}

	@Test
	void prefersTheJobPostingOverThePageAroundIt() {
		String text = extract("""
				<title>Jobs</title><main><p>Similar job: Kubernetes engineer. %s</p></main>
				<script type="application/ld+json">
				{"@graph":[{"@type":"Organization"},{"@type":["JobPosting"],"title":"Java developer",
				"description":"<p>%s</p><ul><li>Docker</li><li>Git</li></ul>","skills":["MySQL","Redis"]}]}
				</script>""".formatted(LONG, LONG));

		assertThat(text).startsWith("Java developer\n\nWe build").contains("Docker\nGit", "MySQL\nRedis")
				.doesNotContain("Kubernetes");
	}

	@Test
	void readsADescriptionThatWasEscapedTwice() {
		String text = extract("""
				<script type="application/ld+json">
				{"@type":"JobPosting","title":"Dev","description":"&lt;p&gt;%s&lt;/p&gt;&lt;p&gt;Docker&lt;/p&gt;"}
				</script>""".formatted(LONG));

		assertThat(text).contains("\n\nDocker").doesNotContain("<p>");
	}

	@Test
	void usesTheMainTextWithoutMenusWhenThereIsNoValidJobPosting() {
		String text = extract("""
				<script type="application/ld+json">{broken</script>
				<nav>Python jobs</nav><h1>Junior  developer</h1>
				<main><p>%s</p><p>React<br>Java</p><aside>Similar: MongoDB</aside></main>
				<footer>Redis</footer>""".formatted(LONG));

		assertThat(text).startsWith("Junior developer\n\nWe build").contains("React\nJava")
				.doesNotContain("Python", "MongoDB", "Redis");
	}

	@Test
	void findsNothingOnAPageThatNeedsJavaScriptOrALogin() {
		assertThat(extract("<div id=root></div><noscript>Turn on JavaScript</noscript>")).isNull();
	}
}
