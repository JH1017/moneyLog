package com.example.moneyLog.ledger;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.moneyLog.user.CurrentUserHolder;
import com.example.moneyLog.user.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ledgers")
public class LedgerController {

	private final LedgerService ledgerService;
	private final CurrentUserHolder currentUserHolder;

	public LedgerController(LedgerService ledgerService, CurrentUserHolder currentUserHolder) {
		this.ledgerService = ledgerService;
		this.currentUserHolder = currentUserHolder;
	}

	@GetMapping
	public List<Ledger> list() {
		return ledgerService.findAccessible(requireActor());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Ledger create(@Valid @RequestBody LedgerRequest request) {
		return ledgerService.create(requireActor(), request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		ledgerService.delete(requireActor(), id);
	}

	private User requireActor() {
		User actor = currentUserHolder.getUser();
		if (actor == null) {
			throw new IllegalArgumentException("사용자를 선택해 주세요. (X-User-Id)");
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
