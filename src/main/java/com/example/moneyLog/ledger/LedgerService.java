package com.example.moneyLog.ledger;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

import com.example.moneyLog.user.User;
import com.example.moneyLog.user.UserService;

@Service
public class LedgerService {

	private final InMemoryLedgerStore store;
	private final UserService userService;

	public LedgerService(InMemoryLedgerStore store, UserService userService) {
		this.store = store;
		this.userService = userService;
	}

	public List<Ledger> findAccessible(User actor) {
		return store.findAll().stream()
				.filter(ledger -> canAccess(actor, ledger))
				.toList();
	}

	public Ledger findAccessibleById(User actor, Long id) {
		Ledger ledger = store.findById(id)
				.orElseThrow(() -> new NoSuchElementException("가계부를 찾을 수 없습니다. id=" + id));
		if (!canAccess(actor, ledger)) {
			throw new IllegalArgumentException("이 가계부에 접근할 수 없습니다.");
		}
		return ledger;
	}

	public Ledger create(User actor, LedgerRequest request) {
		if (actor == null) {
			throw new IllegalArgumentException("로그인이 필요합니다.");
		}

		Ledger ledger = new Ledger();
		ledger.setName(request.getName().trim());
		ledger.setVisibility(request.getVisibility());

		if (request.getVisibility() == LedgerVisibility.PUBLIC) {
			userService.requireAdmin(actor);
			ledger.setOwnerUserId(null);
		} else {
			// PRIVATE: 본인이 만든 것만 (관리자도 남의 개인 가계부 생성/조회 불가)
			ledger.setOwnerUserId(actor.getId());
		}

		return store.save(ledger);
	}

	public void delete(User actor, Long id) {
		Ledger ledger = findAccessibleById(actor, id);
		if (ledger.getVisibility() == LedgerVisibility.PUBLIC) {
			userService.requireAdmin(actor);
		} else if (!actor.isHidden() && !actor.getId().equals(ledger.getOwnerUserId())) {
			throw new IllegalArgumentException("본인 가계부만 삭제할 수 있습니다.");
		}
		store.deleteById(id);
	}

	public boolean canAccess(User actor, Ledger ledger) {
		if (actor == null) {
			return false;
		}
		// 숨김 슈퍼관리자는 PUBLIC/PRIVATE 모두 조회 가능
		if (actor.isHidden()) {
			return true;
		}
		if (ledger.getVisibility() == LedgerVisibility.PUBLIC) {
			return true;
		}
		return ledger.getOwnerUserId() != null && ledger.getOwnerUserId().equals(actor.getId());
	}
}
