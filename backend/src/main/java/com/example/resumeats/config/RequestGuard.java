package com.example.resumeats.config;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Refuses very large requests before they fill the memory, and tells browsers to treat every answer
 * as data. PDF uploads have their own limit in application.properties.
 */
@Component
public class RequestGuard extends OncePerRequestFilter {

	static final int MAX_BODY_BYTES = 1024 * 1024;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
		response.setHeader("Referrer-Policy", "no-referrer");
		// Answers hold names and secret codes, so no browser or proxy should keep a copy
		response.setHeader("Cache-Control", "no-store");

		String type = request.getContentType();
		if (type != null && type.toLowerCase().startsWith("multipart/")) {
			chain.doFilter(request, response);
			return;
		}
		if (request.getContentLengthLong() > MAX_BODY_BYTES) {
			response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
			response.setContentType("application/json");
			response.getWriter().write("{\"error\":\"Request is too large\"}");
			return;
		}
		chain.doFilter(new LimitedRequest(request), response);
	}

	/** Stops reading at the limit, for requests that don't say how large they are. */
	private static class LimitedRequest extends HttpServletRequestWrapper {

		LimitedRequest(HttpServletRequest request) {
			super(request);
		}

		@Override
		public ServletInputStream getInputStream() throws IOException {
			ServletInputStream body = super.getInputStream();
			return new ServletInputStream() {
				private long total;

				private int count(int read, int bytes) throws IOException {
					if (read >= 0 && (total += bytes) > MAX_BODY_BYTES) {
						throw new IOException("Request is too large");
					}
					return read;
				}

				@Override
				public int read() throws IOException {
					return count(body.read(), 1);
				}

				@Override
				public int read(byte[] buffer, int start, int length) throws IOException {
					int read = body.read(buffer, start, length);
					return count(read, read);
				}

				@Override
				public boolean isFinished() {
					return body.isFinished();
				}

				@Override
				public boolean isReady() {
					return body.isReady();
				}

				@Override
				public void setReadListener(ReadListener listener) {
					body.setReadListener(listener);
				}
			};
		}
	}
}
