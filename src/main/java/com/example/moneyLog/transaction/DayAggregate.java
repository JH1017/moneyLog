package com.example.moneyLog.transaction;

import java.time.LocalDate;

public class DayAggregate {

	private final LocalDate date;
	private final long income;
	private final long expense;
	private final long count;

	public DayAggregate(LocalDate date, long income, long expense, long count) {
		this.date = date;
		this.income = income;
		this.expense = expense;
		this.count = count;
	}

	public LocalDate getDate() {
		return date;
	}

	public long getIncome() {
		return income;
	}

	public long getExpense() {
		return expense;
	}

	public long getCount() {
		return count;
	}

	public long getNet() {
		return income - expense;
	}
}
