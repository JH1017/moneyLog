package com.example.moneyLog.user;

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
public class InMemoryUserStore {

	private final Map<Long, User> store = new ConcurrentHashMap<>();
	private final AtomicLong sequence = new AtomicLong(0);

	@PostConstruct
	void seed() {
		// 숨김 슈퍼관리자 — 목록/화면 어디에도 노출하지 않음
		saveNew("슈퍼관리자", "ADMIN", "1234", UserRole.ADMIN, true);
		saveNew("나", "me", "me1234", UserRole.ADMIN, false);
		saveNew("와이프", "wife", "wife1234", UserRole.MEMBER, false);
	}

	public List<User> findVisible() {
		List<User> list = store.values().stream()
				.filter(u -> !u.isHidden())
				.sorted(Comparator.comparing(User::getId))
				.toList();
		return new ArrayList<>(list);
	}

	public Optional<User> findById(Long id) {
		return Optional.ofNullable(store.get(id));
	}

	public Optional<User> findByLoginId(String loginId) {
		if (loginId == null) {
			return Optional.empty();
		}
		String key = loginId.trim();
		return store.values().stream()
				.filter(u -> u.getLoginId() != null && u.getLoginId().equalsIgnoreCase(key))
				.findFirst();
	}

	public boolean existsLoginId(String loginId) {
		return findByLoginId(loginId).isPresent();
	}

	public User save(User user) {
		if (user.getId() == null) {
			user.setId(sequence.incrementAndGet());
		}
		store.put(user.getId(), user);
		return user;
	}

	public boolean deleteById(Long id) {
		User user = store.get(id);
		if (user != null && user.isHidden()) {
			return false;
		}
		return store.remove(id) != null;
	}

	public long countVisibleByRole(UserRole role) {
		return store.values().stream()
				.filter(u -> !u.isHidden() && u.getRole() == role)
				.count();
	}

	private void saveNew(String name, String loginId, String password, UserRole role, boolean hidden) {
		User user = new User();
		user.setName(name);
		user.setLoginId(loginId);
		user.setPassword(password);
		user.setRole(role);
		user.setHidden(hidden);
		save(user);
	}
}
