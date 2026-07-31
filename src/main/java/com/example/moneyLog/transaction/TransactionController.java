package com.example.moneyLog.transaction;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.moneyLog.user.CurrentUserHolder;
import com.example.moneyLog.user.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transactions")
@Validated
public class TransactionController {

	private final TransactionService transactionService;
	private final CurrentUserHolder currentUserHolder;

	public TransactionController(TransactionService transactionService, CurrentUserHolder currentUserHolder) {
		this.transactionService = transactionService;
		this.currentUserHolder = currentUserHolder;
	}

	@GetMapping
	public List<Transaction> list(
			@RequestParam Long ledgerId,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) TransactionType type,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
			@RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to) {
		return transactionService.search(actor(), ledgerId, q, type, category, from, to);
	}

	@GetMapping("/summary")
	public MonthlySummary summary(
			@RequestParam Long ledgerId,
			@RequestParam(required = false) Integer year,
			@RequestParam(required = false) Integer month) {
		YearMonth yearMonth = (year != null && month != null)
				? YearMonth.of(year, month)
				: YearMonth.now();
		return transactionService.summaryFor(actor(), ledgerId, yearMonth);
	}

	@GetMapping("/recent")
	public List<Transaction> recent(
			@RequestParam Long ledgerId,
			@RequestParam(defaultValue = "5") int limit) {
		return transactionService.recent(actor(), ledgerId, Math.min(Math.max(limit, 1), 50));
	}

	@GetMapping("/calendar")
	public List<DayAggregate> calendar(
			@RequestParam Long ledgerId,
			@RequestParam(required = false) Integer year,
			@RequestParam(required = false) Integer month) {
		YearMonth yearMonth = (year != null && month != null)
				? YearMonth.of(year, month)
				: YearMonth.now();
		return transactionService.calendarFor(actor(), ledgerId, yearMonth);
	}

	@GetMapping("/by-date")
	public List<Transaction> byDate(
			@RequestParam Long ledgerId,
			@RequestParam String date) {
		return transactionService.findByDate(actor(), ledgerId, java.time.LocalDate.parse(date));
	}

	@GetMapping("/{id}")
	public Transaction get(@PathVariable Long id) {
		return transactionService.findById(actor(), id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Transaction create(@Valid @RequestBody TransactionRequest request) {
		return transactionService.create(actor(), request);
	}

	@PutMapping("/{id}")
	public Transaction update(@PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
		return transactionService.update(actor(), id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		transactionService.delete(actor(), id);
	}

	private User actor() {
		return currentUserHolder.getUser();
	}

	@ExceptionHandler(NoSuchElementException.class)
	public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(Map.of("message", ex.getMessage()));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(Map.of("message", ex.getMessage()));
	}
}
