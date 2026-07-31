package com.example.moneyLog.user;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final UserService userService;
	private final SessionStore sessionStore;
	private final CurrentUserHolder currentUserHolder;

	public AuthController(UserService userService, SessionStore sessionStore, CurrentUserHolder currentUserHolder) {
		this.userService = userService;
		this.sessionStore = sessionStore;
		this.currentUserHolder = currentUserHolder;
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		User user = userService.authenticate(request.getLoginId(), request.getPassword());
		String token = sessionStore.create(user.getId());
		return new LoginResponse(token, userService.toView(user));
	}

	@PostMapping("/register")
	public LoginResponse register(@Valid @RequestBody RegisterRequest request) {
		User user = userService.register(request);
		String token = sessionStore.create(user.getId());
		return new LoginResponse(token, userService.toView(user));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request) {
		String token = extractToken(request);
		sessionStore.remove(token);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/me")
	public UserView me() {
		User user = currentUserHolder.getUser();
		if (user == null) {
			throw new IllegalArgumentException("로그인이 필요합니다.");
		}
		return userService.toView(user);
	}

	private String extractToken(HttpServletRequest request) {
		String header = request.getHeader("X-Auth-Token");
		if (header != null && !header.isBlank()) {
			return header.trim();
		}
		String auth = request.getHeader("Authorization");
		if (auth != null && auth.startsWith("Bearer ")) {
			return auth.substring(7).trim();
		}
		return null;
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
		boolean loginFail = ex.getMessage() != null && ex.getMessage().contains("아이디 또는 비밀번호");
		HttpStatus status = loginFail ? HttpStatus.UNAUTHORIZED : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(Map.of("message", ex.getMessage()));
	}
}
