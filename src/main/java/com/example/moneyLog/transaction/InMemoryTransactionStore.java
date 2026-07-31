package com.example.moneyLog.transaction;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

@Repository
public class InMemoryTransactionStore {

	private final Map<Long, Transaction> store = new ConcurrentHashMap<>();
	private final AtomicLong sequence = new AtomicLong(0);

	public List<Transaction> findAll() {
		List<Transaction> list = new ArrayList<>(store.values());
		list.sort(Comparator
				.comparing(Transaction::getDate, Comparator.reverseOrder())
				.thenComparing(Transaction::getCreatedAt, Comparator.reverseOrder()));
		return list;
	}

	public Optional<Transaction> findById(Long id) {
		return Optional.ofNullable(store.get(id));
	}

	public Transaction save(Transaction transaction) {
		if (transaction.getId() == null) {
			transaction.setId(sequence.incrementAndGet());
			transaction.setCreatedAt(LocalDateTime.now());
		}
		store.put(transaction.getId(), transaction);
		return transaction;
	}

	public boolean deleteById(Long id) {
		return store.remove(id) != null;
	}
}
