package com.example.resumeats.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.resumeats.dto.FoundSkill;
import com.example.resumeats.exception.SkillServiceUnavailableException;

// Talks to the Python service in nlp/, which finds the skills named in a text.
@Component
public class SkillServiceClient {

	private record TextRequest(String text) {
	}

	private record Mention(String text) {
	}

	private record Skill(String name, List<Mention> mentions) {
	}

	private record SkillsResponse(List<Skill> skills) {
	}

	private record NamesResponse(List<String> names) {
	}

	private final RestClient client;

	SkillServiceClient(String url) {
		this(url, Duration.ofSeconds(2), Duration.ofSeconds(10));
	}

	@Autowired
	public SkillServiceClient(@Value("${skill-service.url}") String url,
			@Value("${skill-service.connect-timeout:2s}") Duration connectTimeout,
			@Value("${skill-service.read-timeout:10s}") Duration readTimeout) {
		// The service only speaks HTTP/1.1. Java would first try to switch it to HTTP/2.
		HttpClient http = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.connectTimeout(connectTimeout)
				.build();
		JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
		requests.setReadTimeout(readTimeout);
		this.client = RestClient.builder().baseUrl(url).requestFactory(requests).build();
	}

	public List<FoundSkill> findSkills(String text) {
		SkillsResponse response = answer(() -> client.post().uri("/skills")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new TextRequest(text))
				.retrieve()
				.body(SkillsResponse.class));
		Map<String, FoundSkill> found = new LinkedHashMap<>();
		for (Skill skill : response.skills()) {
			FoundSkill entry = found.computeIfAbsent(skill.name(),
					name -> new FoundSkill(name, new LinkedHashSet<>()));
			skill.mentions().forEach(mention -> entry.words().add(mention.text()));
		}
		return List.copyOf(found.values());
	}

	public List<String> knownSkills() {
		return answer(() -> client.get().uri("/skills").retrieve().body(NamesResponse.class)).names();
	}

	private static <T> T answer(Supplier<T> call) {
		try {
			T response = call.get();
			if (response == null) {
				throw new SkillServiceUnavailableException(null);
			}
			return response;
		} catch (RestClientException e) {
			throw new SkillServiceUnavailableException(e);
		}
	}
}
