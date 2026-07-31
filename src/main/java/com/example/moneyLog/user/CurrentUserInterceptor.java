package com.example.moneyLog.user;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CurrentUserInterceptor implements HandlerInterceptor {

	public static final String TOKEN_HEADER = "X-Auth-Token";

	private static final Set<String> PUBLIC_PATHS = Set.of(
			"/api/auth/login",
			"/api/auth/register");

	private final UserService userService;
	private final SessionStore sessionStore;
	private final CurrentUserHolder currentUserHolder;

	public CurrentUserInterceptor(
			UserService userService,
			SessionStore sessionStore,
			CurrentUserHolder currentUserHolder) {
		this.userService = userService;
		this.sessionStore = sessionStore;
		this.currentUserHolder = currentUserHolder;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws IOException {
		String path = request.getRequestURI();
		if (PUBLIC_PATHS.contains(path) || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
			return true;
		}

		String token = extractToken(request);
		Long userId = sessionStore.findUserId(token);
		if (userId == null) {
			writeUnauthorized(response, "로그인이 필요합니다.");
			return false;
		}

		try {
			currentUserHolder.setUser(userService.findById(userId));
			return true;
		} catch (java.util.NoSuchElementException ex) {
			sessionStore.remove(token);
			writeUnauthorized(response, "로그인이 필요합니다.");
			return false;
		}
	}

	private String extractToken(HttpServletRequest request) {
		String header = request.getHeader(TOKEN_HEADER);
		if (header != null && !header.isBlank()) {
			return header.trim();
		}
		String auth = request.getHeader("Authorization");
		if (auth != null && auth.startsWith("Bearer ")) {
			return auth.substring(7).trim();
		}
		return null;
	}

	private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.getWriter().write("{\"message\":\"" + message + "\"}");
	}
}
