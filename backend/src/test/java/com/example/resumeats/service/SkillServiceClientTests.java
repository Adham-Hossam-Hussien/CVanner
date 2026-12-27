package com.example.resumeats.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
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
		start(0);
		client = new SkillServiceClient(address());
	}

	private String address() {
		return "http://127.0.0.1:" + server.getAddress().getPort();
	}

	private void start(int port) throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
		server.createContext("/skills", exchange -> {
			received.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			byte[] body = answer.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(status, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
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

	private SkillServiceClient patientClient(Duration wakeTime) {
		return new SkillServiceClient(address(), Duration.ofSeconds(2), Duration.ofSeconds(10), wakeTime);
	}

	@Test
	void waitsForAServiceThatIsWakingUp() throws Exception {
		SkillServiceClient patient = patientClient(Duration.ofSeconds(20));
		int port = server.getAddress().getPort();
		server.stop(0);
		CompletableFuture<List<FoundSkill>> found = CompletableFuture.supplyAsync(() -> patient.findSkills("Java"));
		assertThrows(java.util.concurrent.TimeoutException.class, () -> found.get(1200, TimeUnit.MILLISECONDS));
		start(port);
		assertEquals(List.of(), found.get(10, TimeUnit.SECONDS));
	}

	@Test
	void stopsWaitingWhenTheServiceStaysDown() {
		SkillServiceClient patient = patientClient(Duration.ofSeconds(1));
		server.stop(0);
		assertThrows(SkillServiceUnavailableException.class, () -> patient.findSkills("Java"));
	}
}
