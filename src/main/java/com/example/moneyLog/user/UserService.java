package com.example.moneyLog.user;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

@Service
public class UserService {

	private final InMemoryUserStore store;

	public UserService(InMemoryUserStore store) {
		this.store = store;
	}

	public List<User> findAllVisible() {
		return store.findVisible();
	}

	public User findById(Long id) {
		return store.findById(id)
				.orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다. id=" + id));
	}

	public User authenticate(String loginId, String password) {
		User user = store.findByLoginId(loginId)
				.orElseThrow(() -> new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다."));
		if (user.getPassword() == null || !user.getPassword().equals(password)) {
			throw new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다.");
		}
		return user;
	}

	public User create(User actor, UserRequest request) {
		requireSuperAdmin(actor);
		return createVisibleUser(
				request.getName(),
				request.getLoginId(),
				request.getPassword(),
				request.getRole());
	}

	public User register(RegisterRequest request) {
		return createVisibleUser(
				request.getName(),
				request.getLoginId(),
				request.getPassword(),
				UserRole.MEMBER);
	}

	private User createVisibleUser(String name, String loginIdRaw, String password, UserRole role) {
		String loginId = loginIdRaw.trim();
		if ("ADMIN".equalsIgnoreCase(loginId)) {
			throw new IllegalArgumentException("사용할 수 없는 아이디입니다.");
		}
		if (store.existsLoginId(loginId)) {
			throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
		}
		User user = new User();
		user.setName(name.trim());
		user.setLoginId(loginId);
		user.setPassword(password);
		user.setRole(role);
		user.setHidden(false);
		return store.save(user);
	}

	public User updateProfile(User actor, ProfileUpdateRequest request) {
		if (actor == null) {
			throw new IllegalArgumentException("로그인이 필요합니다.");
		}
		actor.setName(request.getName().trim());
		if (request.getPassword() != null && !request.getPassword().isBlank()) {
			if (request.getPassword().length() < 4) {
				throw new IllegalArgumentException("비밀번호는 4자 이상이어야 합니다.");
			}
			actor.setPassword(request.getPassword());
		}
		return store.save(actor);
	}

	public void delete(User actor, Long id) {
		requireSuperAdmin(actor);
		User target = findById(id);
		if (target.isHidden()) {
			throw new IllegalArgumentException("이 계정은 삭제할 수 없습니다.");
		}
		if (target.getId().equals(actor.getId())) {
			throw new IllegalArgumentException("자기 자신은 삭제할 수 없습니다.");
		}
		if (!store.deleteById(id)) {
			throw new IllegalArgumentException("사용자를 삭제할 수 없습니다.");
		}
	}

	public void requireAdmin(User actor) {
		if (actor == null || actor.getRole() != UserRole.ADMIN) {
			throw new IllegalArgumentException("관리자만 할 수 있는 작업입니다.");
		}
	}

	public void requireSuperAdmin(User actor) {
		if (actor == null || !actor.isHidden()) {
			throw new IllegalArgumentException("슈퍼관리자만 할 수 있는 작업입니다.");
		}
	}

	public boolean isSuperAdmin(User actor) {
		return actor != null && actor.isHidden();
	}

	public UserView toView(User user) {
		return new UserView(user.getId(), user.getName(), user.getLoginId(), user.getRole(), user.isHidden());
	}
}
