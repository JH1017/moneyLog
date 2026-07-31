package com.example.moneyLog.category;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

import com.example.moneyLog.transaction.TransactionType;

@Service
public class CategoryService {

	private final InMemoryCategoryStore store;

	public CategoryService(InMemoryCategoryStore store) {
		this.store = store;
	}

	public List<Category> findAll() {
		return store.findAll();
	}

	public List<Category> findByType(TransactionType type) {
		return store.findByType(type);
	}

	public Category findById(Long id) {
		return store.findById(id)
				.orElseThrow(() -> new NoSuchElementException("카테고리를 찾을 수 없습니다. id=" + id));
	}

	public Category create(CategoryRequest request) {
		String name = request.getName().trim();
		if (store.findByNameAndType(name, request.getType()).isPresent()) {
			throw new IllegalArgumentException("같은 구분에 이미 있는 카테고리입니다.");
		}
		Category category = new Category();
		category.setName(name);
		category.setType(request.getType());
		return store.save(category);
	}

	public void delete(Long id) {
		if (!store.deleteById(id)) {
			throw new NoSuchElementException("카테고리를 찾을 수 없습니다. id=" + id);
		}
	}

	public boolean existsByNameAndType(String name, TransactionType type) {
		return store.findByNameAndType(name, type).isPresent();
	}
}
