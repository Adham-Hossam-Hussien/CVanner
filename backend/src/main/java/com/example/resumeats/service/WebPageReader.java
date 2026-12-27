package com.example.resumeats.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.function.Predicate;

import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.SystemDefaultDnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.SocketConfig;
import org.apache.hc.core5.util.Timeout;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;

/**
 * Downloads a public web page. The address comes from a visitor, so it must never reach this
 * machine or the network behind it: only public addresses on the normal web ports are opened.
 * The check runs in the DNS resolver, on the same address the connection then uses, and again
 * for every redirect.
 */
@Component
public class WebPageReader {

	/** The site answered, but doesn't allow this visit: it needs a login or limits automated visits. */
	static class RefusedException extends IOException {
		RefusedException(int status) {
			super("Refused with status " + status);
		}
	}

	// 999 is LinkedIn's own status for this
	private static final Set<Integer> REFUSALS = Set.of(401, 403, 429, 999);

	private static final int MAX_BYTES = 3 * 1024 * 1024;
	private static final int MAX_REDIRECTS = 5;
	private static final Timeout SOCKET_TIMEOUT = Timeout.ofSeconds(8);
	private static final Duration TOTAL_TIME = Duration.ofSeconds(20);

	private final CloseableHttpClient client;
	private final Predicate<URI> allowedUri;

	@Autowired
	public WebPageReader() {
		this(WebPageReader::isPublic, WebPageReader::isWebAddress);
	}

	// Tests use this to allow a server on this machine
	WebPageReader(Predicate<InetAddress> allowedAddress, Predicate<URI> allowedUri) {
		this.allowedUri = allowedUri;
		this.client = HttpClients.custom()
				.setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
						.setDnsResolver(new CheckedDnsResolver(allowedAddress))
						.setDefaultConnectionConfig(ConnectionConfig.custom()
								.setConnectTimeout(SOCKET_TIMEOUT)
								.setSocketTimeout(SOCKET_TIMEOUT)
								.build())
						.setDefaultSocketConfig(SocketConfig.custom().setSoTimeout(SOCKET_TIMEOUT).build())
						.setMaxConnTotal(20)
						.build())
				.setDefaultRequestConfig(RequestConfig.custom()
						.setConnectionRequestTimeout(SOCKET_TIMEOUT)
						.setResponseTimeout(SOCKET_TIMEOUT)
						.build())
				.setUserAgent("Mozilla/5.0 (compatible; JobOfferReader/1.0)")
				.disableRedirectHandling()
				.disableAutomaticRetries()
				.disableCookieManagement()
				.disableAuthCaching()
				.build();
	}

	@PreDestroy
	void close() throws IOException {
		client.close();
	}

	public Document read(URI start) throws IOException {
		long deadline = System.nanoTime() + TOTAL_TIME.toNanos();
		URI uri = start;
		for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
			if (!allowedUri.test(uri)) {
				throw new IOException("Address not allowed");
			}
			URI current = uri;
			Step step = client.execute(request(current), response -> handle(current, response, deadline));
			if (step.page() != null) {
				return step.page();
			}
			uri = step.next();
		}
		throw new IOException("Too many redirects");
	}

	/** Either the page, or the next address to open. */
	private record Step(Document page, URI next) {
	}

	private static HttpGet request(URI uri) throws IOException {
		try {
			HttpGet get = new HttpGet(uri);
			get.setHeader("Accept", "text/html,application/xhtml+xml,text/plain;q=0.8");
			get.setHeader("Accept-Language", "en,*;q=0.5");
			return get;
		} catch (IllegalArgumentException | IllegalStateException e) {
			throw new IOException("Address not allowed", e);
		}
	}

	private static Step handle(URI uri, ClassicHttpResponse response, long deadline) throws IOException {
		int status = response.getCode();
		Header location = response.getFirstHeader("Location");
		if (status >= 300 && status < 400 && location != null) {
			try {
				return new Step(null, uri.resolve(location.getValue().trim()));
			} catch (IllegalArgumentException e) {
				throw new IOException("Bad redirect", e);
			}
		}
		if (REFUSALS.contains(status)) {
			throw new RefusedException(status);
		}
		HttpEntity entity = response.getEntity();
		if (status != 200 || entity == null) {
			throw new IOException("Unexpected status " + status);
		}
		ContentType type = ContentType.parseLenient(entity.getContentType());
		String mimeType = type == null ? "" : type.getMimeType().toLowerCase();
		boolean plain = mimeType.equals("text/plain");
		if (!plain && !mimeType.equals("text/html") && !mimeType.equals("application/xhtml+xml")) {
			throw new IOException("Not a web page: " + mimeType);
		}
		byte[] body = readLimited(entity.getContent(), deadline);
		return new Step(parse(body, type.getCharset(), plain, uri.toString()), null);
	}

	private static byte[] readLimited(InputStream in, long deadline) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[8192];
		int read;
		while ((read = in.read(buffer)) != -1) {
			out.write(buffer, 0, read);
			if (out.size() > MAX_BYTES) {
				throw new IOException("Page is too large");
			}
			if (System.nanoTime() > deadline) {
				throw new IOException("Page took too long");
			}
		}
		return out.toByteArray();
	}

	private static Document parse(byte[] body, Charset charset, boolean plain, String address) throws IOException {
		if (plain) {
			Document page = Document.createShell(address);
			page.body().appendElement("pre").text(new String(body, charset == null ? StandardCharsets.UTF_8 : charset));
			return page;
		}
		// Without a charset in the header, jsoup looks for one in the page's own meta tags
		return Jsoup.parse(new ByteArrayInputStream(body), charset == null ? null : charset.name(), address);
	}

	/** An http(s) address on its normal port, without a login in it. */
	static boolean isWebAddress(URI uri) {
		String scheme = uri.getScheme();
		if (scheme == null || uri.getHost() == null || uri.getRawUserInfo() != null) {
			return false;
		}
		int port = uri.getPort();
		return switch (scheme.toLowerCase()) {
			case "http" -> port == -1 || port == 80;
			case "https" -> port == -1 || port == 443;
			default -> false;
		};
	}

	/** False for this machine, private networks, cloud metadata and other reserved ranges. */
	static boolean isPublic(InetAddress address) {
		if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
				|| address.isSiteLocalAddress() || address.isMulticastAddress()) {
			return false;
		}
		byte[] b = address.getAddress();
		int first = b[0] & 0xff;
		int second = b[1] & 0xff;
		if (address instanceof Inet4Address) {
			int third = b[2] & 0xff;
			return !(first == 0 || first >= 240
					|| (first == 100 && second >= 64 && second < 128)
					|| (first == 192 && second == 0 && (third == 0 || third == 2))
					|| (first == 198 && (second == 18 || second == 19))
					|| (first == 198 && second == 51 && third == 100)
					|| (first == 203 && second == 0 && third == 113));
		}
		if (address instanceof Inet6Address) {
			// Only 2000::/3 is public. Leave out the ranges in it that can wrap an IPv4 address,
			// Teredo (2001::/32) and 6to4 (2002::/16), and the documentation range.
			if ((first & 0xe0) != 0x20 || (first == 0x20 && second == 0x02)) {
				return false;
			}
			boolean prefix2001 = first == 0x20 && second == 0x01;
			return !(prefix2001 && ((b[2] == 0 && b[3] == 0) || (b[2] == 0x0d && (b[3] & 0xff) == 0xb8)));
		}
		return false;
	}

	private record CheckedDnsResolver(Predicate<InetAddress> allowed) implements DnsResolver {

		@Override
		public InetAddress[] resolve(String host) throws UnknownHostException {
			InetAddress[] addresses = SystemDefaultDnsResolver.INSTANCE.resolve(host);
			for (InetAddress address : addresses) {
				if (!allowed.test(address)) {
					throw new UnknownHostException("Address not allowed");
				}
			}
			return addresses;
		}

		@Override
		public String resolveCanonicalHostname(String host) {
			return host;
		}
	}
}
