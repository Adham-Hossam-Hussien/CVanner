package com.example.resumeats.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import org.jsoup.nodes.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sun.net.httpserver.HttpServer;

class WebPageReaderTests {

	private final AtomicInteger requests = new AtomicInteger();
	private HttpServer server;
	private WebPageReader localReader;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.start();
		localReader = new WebPageReader(InetAddress::isLoopbackAddress, uri -> true);
	}

	@AfterEach
	void stop() throws IOException {
		server.stop(0);
		localReader.close();
	}

	private URI serve(String path, int status, String header, String value, byte[] body) {
		server.createContext(path, exchange -> {
			requests.incrementAndGet();
			exchange.getResponseHeaders().set(header, value);
			exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
	}

	private static byte[] bytes(String text) {
		return text.getBytes(StandardCharsets.UTF_8);
	}

	@Test
	void followsARedirectToThePage() throws IOException {
		serve("/job", 200, "Content-Type", "text/html; charset=utf-8", bytes("<p>Café</p>"));
		URI start = serve("/short", 302, "Location", "/job", new byte[0]);

		Document page = localReader.read(start);

		assertThat(page.text()).contains("Café");
		assertThat(page.location()).endsWith("/job");
	}

	@Test
	void refusesARedirectToAPrivateAddress() {
		URI start = serve("/out", 302, "Location", "http://10.0.0.1/", new byte[0]);

		assertThatThrownBy(() -> localReader.read(start)).isInstanceOf(IOException.class)
				.hasMessageContaining("not allowed");
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 403, 429, 999 })
	void tellsARefusalApartFromOtherFailures(int status) {
		URI refused = serve("/refused", status, "Content-Type", "text/html", bytes("<p>Sign in</p>"));
		URI gone = serve("/gone", 404, "Content-Type", "text/html", bytes("<p>Gone</p>"));

		assertThatThrownBy(() -> localReader.read(refused)).isInstanceOf(WebPageReader.RefusedException.class);
		assertThatThrownBy(() -> localReader.read(gone)).isInstanceOf(IOException.class)
				.isNotInstanceOf(WebPageReader.RefusedException.class);
	}

	@Test
	void stopsAfterTooManyRedirects() {
		URI loop = serve("/loop", 302, "Location", "/loop", new byte[0]);

		assertThatThrownBy(() -> localReader.read(loop)).hasMessageContaining("Too many redirects");
	}

	@Test
	void refusesFilesAndHugePages() {
		URI pdf = serve("/pdf", 200, "Content-Type", "application/pdf", bytes("%PDF"));
		URI huge = serve("/huge", 200, "Content-Type", "text/html", new byte[3 * 1024 * 1024 + 1]);

		assertThatThrownBy(() -> localReader.read(pdf)).hasMessageContaining("Not a web page");
		assertThatThrownBy(() -> localReader.read(huge)).hasMessageContaining("too large");
	}

	@ParameterizedTest
	@ValueSource(strings = { "127.0.0.1", "localhost", "2130706433", "[::1]" })
	void neverConnectsToThisMachine(String host) throws IOException {
		serve("/", 200, "Content-Type", "text/html", bytes("secret"));
		// The normal address check, with the test server's port allowed
		WebPageReader reader = new WebPageReader(WebPageReader::isPublic, uri -> true);
		URI uri = URI.create("http://" + host + ":" + server.getAddress().getPort() + "/");

		assertThatThrownBy(() -> reader.read(uri)).isInstanceOf(IOException.class);
		assertThat(requests).hasValue(0);
		reader.close();
	}

	@ParameterizedTest
	@ValueSource(strings = { "0.0.0.0", "10.1.2.3", "100.64.0.1", "127.0.0.1", "169.254.169.254", "172.16.0.1",
			"192.168.1.1", "198.18.0.1", "224.0.0.1", "255.255.255.255", "::", "::1", "::ffff:10.0.0.1", "fe80::1",
			"fd00:ec2::254", "64:ff9b::a00:1", "2002:a00:1::", "2001:0:a00:1::" })
	void treatsReservedAddressesAsPrivate(String address) throws IOException {
		assertThat(WebPageReader.isPublic(InetAddress.getByName(address))).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = { "8.8.8.8", "172.32.0.1", "100.128.0.1", "2606:4700:4700::1111" })
	void allowsPublicAddresses(String address) throws IOException {
		assertThat(WebPageReader.isPublic(InetAddress.getByName(address))).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = { "file:///etc/passwd", "ftp://example.com/", "http://example.com:3306/",
			"https://user:pass@example.com/", "https:/nohost" })
	void allowsOnlyNormalWebAddresses(String address) {
		assertThat(WebPageReader.isWebAddress(URI.create(address))).isFalse();
	}
}
