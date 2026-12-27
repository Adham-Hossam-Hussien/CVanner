package com.example.resumeats.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Finds the visitor's own address when the site runs on Vercel and the backend on Railway, so the
 * limits count each visitor apart. Anyone can write an address in a header, so Vercel's is believed
 * only together with the secret that Vercel adds. Without it, the address that Railway saw counts.
 */
@Component
@ConditionalOnProperty(name = "visitor.behind-proxy", havingValue = "true")
public class VisitorAddress extends OncePerRequestFilter {

	private final byte[] secret;

	public VisitorAddress(@Value("${visitor.origin-secret:}") String secret) {
		this.secret = secret.strip().getBytes(StandardCharsets.UTF_8);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String address = addressOf(request);
		chain.doFilter(new HttpServletRequestWrapper(request) {
			@Override
			public String getRemoteAddr() {
				return address;
			}
		}, response);
	}

	private String addressOf(HttpServletRequest request) {
		if (cameThroughTheSite(request)) {
			for (String header : new String[] { "X-Vercel-Forwarded-For", "X-Forwarded-For" }) {
				String first = first(request.getHeader(header));
				if (!first.isEmpty()) {
					return first;
				}
			}
		}
		String seenByRailway = first(request.getHeader("X-Real-IP"));
		return seenByRailway.isEmpty() ? request.getRemoteAddr() : seenByRailway;
	}

	private boolean cameThroughTheSite(HttpServletRequest request) {
		String sent = request.getHeader("X-Origin-Secret");
		return secret.length > 0 && sent != null
				&& MessageDigest.isEqual(secret, sent.getBytes(StandardCharsets.UTF_8));
	}

	private static String first(String addresses) {
		return addresses == null ? "" : addresses.split(",", 2)[0].strip();
	}
}
