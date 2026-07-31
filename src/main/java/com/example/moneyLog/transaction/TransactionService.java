package com.example.moneyLog.transaction;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.moneyLog.category.CategoryService;
import com.example.moneyLog.ledger.Ledger;
import com.example.moneyLog.ledger.LedgerService;
import com.example.moneyLog.user.User;

@Service
public class TransactionService {

	private final InMemoryTransactionStore store;
	private final CategoryService categoryService;
	private final LedgerService ledgerService;

	public TransactionService(InMemoryTransactionStore store, CategoryService categoryService,
			LedgerService ledgerService) {
		this.store = store;
		this.categoryService = categoryService;
		this.ledgerService = ledgerService;
	}

	public List<Transaction> findAll(User actor, Long ledgerId) {
		return search(actor, ledgerId, null, null, null, null, null);
	}

	public List<Transaction> search(
			User actor,
			Long ledgerId,
			String query,
			TransactionType type,
			String category,
			LocalDate from,
			LocalDate to) {
		String q = query == null ? "" : query.trim().toLowerCase();
		String categoryFilter = category == null ? "" : category.trim();

		return findAllBase(actor, ledgerId).stream()
				.filter(tx -> type == null || tx.getType() == type)
				.filter(tx -> categoryFilter.isEmpty() || tx.getCategory().equalsIgnoreCase(categoryFilter))
				.filter(tx -> from == null || !tx.getDate().isBefore(from))
				.filter(tx -> to == null || !tx.getDate().isAfter(to))
				.filter(tx -> q.isEmpty()
						|| tx.getTitle().toLowerCase().contains(q)
						|| tx.getCategory().toLowerCase().contains(q))
				.toList();
	}

	private List<Transaction> findAllBase(User actor, Long ledgerId) {
		Ledger ledger = ledgerService.findAccessibleById(requireActor(actor), ledgerId);
		return store.findAll().stream()
				.filter(tx -> ledger.getId().equals(tx.getLedgerId()))
				.toList();
	}

	public Transaction findById(User actor, Long id) {
		Transaction tx = store.findById(id)
				.orElseThrow(() -> new NoSuchElementException("거래를 찾을 수 없습니다. id=" + id));
		ledgerService.findAccessibleById(requireActor(actor), tx.getLedgerId());
		return tx;
	}

	public Transaction create(User actor, TransactionRequest request) {
		User user = requireActor(actor);
		ledgerService.findAccessibleById(user, request.getLedgerId());

		Transaction transaction = new Transaction();
		transaction.setCreatedByUserId(user.getId());
		apply(request, transaction);
		return store.save(transaction);
	}

	public Transaction update(User actor, Long id, TransactionRequest request) {
		Transaction transaction = findById(actor, id);
		ledgerService.findAccessibleById(requireActor(actor), request.getLedgerId());
		apply(request, transaction);
		return store.save(transaction);
	}

	public void delete(User actor, Long id) {
		Transaction transaction = findById(actor, id);
		store.deleteById(transaction.getId());
	}

	public MonthlySummary summaryFor(User actor, Long ledgerId, YearMonth yearMonth) {
		List<Transaction> all = findAll(actor, ledgerId);
		LocalDate monthStart = yearMonth.atDay(1);

		long carryOver = all.stream()
				.filter(tx -> tx.getDate().isBefore(monthStart))
				.mapToLong(this::signedAmount)
				.sum();

		List<Transaction> inMonth = all.stream()
				.filter(tx -> YearMonth.from(tx.getDate()).equals(yearMonth))
				.toList();

		long income = inMonth.stream()
				.filter(tx -> tx.getType() == TransactionType.INCOME)
				.mapToLong(Transaction::getAmount)
				.sum();
		long expense = inMonth.stream()
				.filter(tx -> tx.getType() == TransactionType.EXPENSE)
				.mapToLong(Transaction::getAmount)
				.sum();

		YearMonth previous = yearMonth.minusMonths(1);
		long previousMonthExpense = all.stream()
				.filter(tx -> YearMonth.from(tx.getDate()).equals(previous))
				.filter(tx -> tx.getType() == TransactionType.EXPENSE)
				.mapToLong(Transaction::getAmount)
				.sum();

		return new MonthlySummary(
				yearMonth.getYear(),
				yearMonth.getMonthValue(),
				carryOver,
				income,
				expense,
				inMonth.size(),
				previousMonthExpense);
	}

	public List<DayAggregate> calendarFor(User actor, Long ledgerId, YearMonth yearMonth) {
		List<Transaction> inMonth = findAll(actor, ledgerId).stream()
				.filter(tx -> YearMonth.from(tx.getDate()).equals(yearMonth))
				.toList();

		Map<LocalDate, List<Transaction>> byDate = inMonth.stream()
				.collect(Collectors.groupingBy(Transaction::getDate));

		List<DayAggregate> days = new ArrayList<>();
		for (int day = 1; day <= yearMonth.lengthOfMonth(); day++) {
			LocalDate date = yearMonth.atDay(day);
			List<Transaction> list = byDate.getOrDefault(date, List.of());
			long income = list.stream()
					.filter(tx -> tx.getType() == TransactionType.INCOME)
					.mapToLong(Transaction::getAmount)
					.sum();
			long expense = list.stream()
					.filter(tx -> tx.getType() == TransactionType.EXPENSE)
					.mapToLong(Transaction::getAmount)
					.sum();
			days.add(new DayAggregate(date, income, expense, list.size()));
		}
		return days;
	}

	public List<Transaction> findByDate(User actor, Long ledgerId, LocalDate date) {
		return findAll(actor, ledgerId).stream()
				.filter(tx -> tx.getDate().equals(date))
				.sorted(Comparator
						.comparing(Transaction::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
				.toList();
	}

	public List<Transaction> recent(User actor, Long ledgerId, int limit) {
		return findAll(actor, ledgerId).stream().limit(limit).toList();
	}

	private long signedAmount(Transaction tx) {
		return tx.getType() == TransactionType.INCOME ? tx.getAmount() : -tx.getAmount();
	}

	private void apply(TransactionRequest request, Transaction transaction) {
		String category = request.getCategory().trim();
		if (!categoryService.existsByNameAndType(category, request.getType())) {
			throw new IllegalArgumentException("선택한 카테고리가 없습니다. 설정에서 먼저 추가해 주세요.");
		}
		transaction.setLedgerId(request.getLedgerId());
		transaction.setType(request.getType());
		transaction.setAmount(request.getAmount());
		transaction.setTitle(request.getTitle().trim());
		transaction.setCategory(category);
		transaction.setDate(request.getDate() != null ? request.getDate() : LocalDate.now());
	}

	private User requireActor(User actor) {
		if (actor == null) {
			throw new IllegalArgumentException("사용자를 선택해 주세요. (X-User-Id)");
		}
		return actor;
	}
}
