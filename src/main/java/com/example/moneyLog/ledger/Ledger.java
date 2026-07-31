package com.example.moneyLog.ledger;

public class Ledger {

	private Long id;
	private String name;
	private LedgerVisibility visibility;
	private Long ownerUserId;

	public Ledger() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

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
