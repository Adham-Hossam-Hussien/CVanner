package com.example.resumeats.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.resumeats.dto.FoundSkill;
import com.example.resumeats.exception.SkillServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;

class SkillServiceClientTests {

	private final AtomicReference<String> received = new AtomicReference<>();
	private int status = 200;
	private String answer = "{\"skills\":[]}";
	private HttpServer server;
	private SkillServiceClient client;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/skills", exchange -> {
			received.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			byte[] body = answer.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(status, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		client = new SkillServiceClient("http://127.0.0.1:" + server.getAddress().getPort());
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	@Test
	void returnsEachSkillWithTheWordsUsedForIt() {
		answer = """
				{"skills":[{"id":"x","name":"PostgreSQL","source":"cvanner","mentions":[
				  {"text":"Postgres","start":0,"end":8,"line":"a"},
				  {"text":"PostgreSQL","start":9,"end":19,"line":"b"},
				  {"text":"Postgres","start":20,"end":28,"line":"c"}]}]}""";
		assertEquals(List.of(new FoundSkill("PostgreSQL", Set.of("Postgres", "PostgreSQL"))),
				client.findSkills("Café"));
		assertEquals("{\"text\":\"Café\"}", received.get());
	}

	@Test
	void reportsAServiceThatFails() {
		status = 500;
		assertThrows(SkillServiceUnavailableException.class, () -> client.findSkills("Java"));
	}

	@Test
	void reportsAServiceThatIsNotRunning() {
		server.stop(0);
		assertThrows(SkillServiceUnavailableException.class, () -> client.findSkills("Java"));
	}
}
