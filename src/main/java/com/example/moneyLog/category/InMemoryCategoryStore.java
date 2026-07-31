package com.example.moneyLog.category;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

import com.example.moneyLog.transaction.TransactionType;

import jakarta.annotation.PostConstruct;

@Repository
public class InMemoryCategoryStore {

	private final Map<Long, Category> store = new ConcurrentHashMap<>();
	private final AtomicLong sequence = new AtomicLong(0);

	@PostConstruct
	void seed() {
		saveNew("식비", TransactionType.EXPENSE);
		saveNew("교통", TransactionType.EXPENSE);
		saveNew("생활", TransactionType.EXPENSE);
		saveNew("주거", TransactionType.EXPENSE);
		saveNew("문화", TransactionType.EXPENSE);
		saveNew("급여", TransactionType.INCOME);
		saveNew("용돈", TransactionType.INCOME);
		saveNew("기타수입", TransactionType.INCOME);
	}

	public List<Category> findAll() {
		List<Category> list = new ArrayList<>(store.values());
		list.sort(Comparator
				.comparing(Category::getType)
				.thenComparing(Category::getName));
		return list;
	}

	public List<Category> findByType(TransactionType type) {
		return findAll().stream()
				.filter(c -> c.getType() == type)
				.toList();
	}

	public Optional<Category> findById(Long id) {
		return Optional.ofNullable(store.get(id));
	}

	public Optional<Category> findByNameAndType(String name, TransactionType type) {
		return store.values().stream()
				.filter(c -> c.getType() == type && c.getName().equalsIgnoreCase(name))
				.findFirst();
	}

	public Category save(Category category) {
		if (category.getId() == null) {
			category.setId(sequence.incrementAndGet());
		}
		store.put(category.getId(), category);
		return category;
	}

	public boolean deleteById(Long id) {
		return store.remove(id) != null;
	}

	private void saveNew(String name, TransactionType type) {
		Category category = new Category();
		category.setName(name);
		category.setType(type);
		save(category);
	}
}
