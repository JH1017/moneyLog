package com.example.moneyLog.ledger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;

@Repository
@org.springframework.context.annotation.DependsOn("inMemoryUserStore")
public class InMemoryLedgerStore {

	private final Map<Long, Ledger> store = new ConcurrentHashMap<>();
	private final AtomicLong sequence = new AtomicLong(0);

	@PostConstruct
	void seed() {
		// user seed: 1=숨김 ADMIN, 2=나, 3=와이프
		saveNew("생활비", LedgerVisibility.PUBLIC, null);
		saveNew("내 개인", LedgerVisibility.PRIVATE, 2L);
		saveNew("와이프 개인", LedgerVisibility.PRIVATE, 3L);
	}

	public List<Ledger> findAll() {
		List<Ledger> list = new ArrayList<>(store.values());
		list.sort(Comparator.comparing(Ledger::getId));
		return list;
	}

	public Optional<Ledger> findById(Long id) {
		return Optional.ofNullable(store.get(id));
	}

	public Ledger save(Ledger ledger) {
		if (ledger.getId() == null) {
			ledger.setId(sequence.incrementAndGet());
		}
		store.put(ledger.getId(), ledger);
		return ledger;
	}

	public boolean deleteById(Long id) {
		return store.remove(id) != null;
	}

	private void saveNew(String name, LedgerVisibility visibility, Long ownerUserId) {
		Ledger ledger = new Ledger();
		ledger.setName(name);
		ledger.setVisibility(visibility);
		ledger.setOwnerUserId(ownerUserId);
		save(ledger);
	}
}
