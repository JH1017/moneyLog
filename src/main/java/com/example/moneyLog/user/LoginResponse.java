package com.example.moneyLog.user;

public class LoginResponse {

	private final String token;
	private final UserView user;

	public LoginResponse(String token, UserView user) {
		this.token = token;
		this.user = user;
	}

	public String getToken() {
		return token;
	}

	public UserView getUser() {
		return user;
	}
}
