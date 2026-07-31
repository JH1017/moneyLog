package com.example.moneyLog.ledger;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LedgerRequest {

	@NotBlank
	@Size(max = 50)
	private String name;

	@NotNull
	private LedgerVisibility visibility;

	private Long ownerUserId;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public LedgerVisibility getVisibility() {
		return visibility;
	}

	public void setVisibility(LedgerVisibility visibility) {
		this.visibility = visibility;
	}

	public Long getOwnerUserId() {
		return ownerUserId;
	}

	public void setOwnerUserId(Long ownerUserId) {
		this.ownerUserId = ownerUserId;
	}
}
