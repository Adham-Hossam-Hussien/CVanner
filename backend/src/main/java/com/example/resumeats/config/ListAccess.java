package com.example.resumeats.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Hides the addresses that show other people's CV details or job offers. There is no login yet, so
 * anyone could read them. The site doesn't use them. Set lists.enabled=true only on your own computer.
 */
@Configuration
public class ListAccess implements WebMvcConfigurer {

	private static final String[] LISTS = { "/api/candidates/**", "/api/matches/jobs/**", "/api/jobs/page" };

	private final boolean enabled;

	public ListAccess(@Value("${lists.enabled:false}") boolean enabled) {
		this.enabled = enabled;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		if (enabled) {
			return;
		}
		registry.addInterceptor(new HandlerInterceptor() {
			@Override
			public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND);
			}
		}).addPathPatterns(LISTS);
	}
}
