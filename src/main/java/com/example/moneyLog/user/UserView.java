package com.example.moneyLog.user;

public class UserView {

	private final Long id;
	private final String name;
	private final String loginId;
	private final UserRole role;
	private final boolean superAdmin;

	public UserView(Long id, String name, String loginId, UserRole role, boolean hidden) {
		this.id = id;
		this.name = name;
		// 숨김 슈퍼계정은 로그인 아이디를 API로 절대 내려주지 않음
		this.loginId = hidden ? null : loginId;
		this.role = role;
		this.superAdmin = hidden;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getLoginId() {
		return loginId;
	}

	public UserRole getRole() {
		return role;
	}

	public boolean isSuperAdmin() {
		return superAdmin;
	}
}
