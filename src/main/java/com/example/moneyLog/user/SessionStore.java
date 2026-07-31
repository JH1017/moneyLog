package com.example.moneyLog.user;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
public class SessionStore {

	private final Map<String, Long> tokenToUserId = new ConcurrentHashMap<>();

	public String create(Long userId) {
		String token = UUID.randomUUID().toString().replace("-", "");
		tokenToUserId.put(token, userId);
		return token;
	}

	public Long findUserId(String token) {
		if (token == null || token.isBlank()) {
			return null;
		}
		return tokenToUserId.get(token);
	}

	public void remove(String token) {
		if (token != null) {
			tokenToUserId.remove(token);
		}
	}
}
