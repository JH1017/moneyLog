package com.example.moneyLog.user;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;
	private final CurrentUserHolder currentUserHolder;

	public UserController(UserService userService, CurrentUserHolder currentUserHolder) {
		this.userService = userService;
		this.currentUserHolder = currentUserHolder;
	}

	@GetMapping
	public List<UserView> list() {
		User actor = requireActor();
		if (userService.isSuperAdmin(actor)) {
			return userService.findAllVisible().stream()
					.map(userService::toView)
					.toList();
		}
		return List.of(userService.toView(actor));
	}

	@PutMapping("/me")
	public UserView updateMe(@Valid @RequestBody ProfileUpdateRequest request) {
		return userService.toView(userService.updateProfile(requireActor(), request));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UserView create(@Valid @RequestBody UserRequest request) {
		return userService.toView(userService.create(requireActor(), request));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		userService.delete(requireActor(), id);
	}

	private User requireActor() {
		User actor = currentUserHolder.getUser();
		if (actor == null) {
			throw new IllegalArgumentException("로그인이 필요합니다.");
		}
		return actor;
	}

	@ExceptionHandler(NoSuchElementException.class)
	public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", ex.getMessage()));
	}
}
