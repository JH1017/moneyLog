package com.example.moneyLog.transaction;

public class MonthlySummary {

	private final int year;
	private final int month;
	private final long carryOver;
	private final long income;
	private final long expense;
	private final long monthNet;
	private final long balance;
	private final long count;
	private final long previousMonthExpense;
	private final long savedVsLastMonth;

	public MonthlySummary(
			int year,
			int month,
			long carryOver,
			long income,
			long expense,
			long count,
			long previousMonthExpense) {
		this.year = year;
		this.month = month;
		this.carryOver = carryOver;
		this.income = income;
		this.expense = expense;
		this.monthNet = income - expense;
		this.balance = carryOver + income - expense;
		this.count = count;
		this.previousMonthExpense = previousMonthExpense;
		this.savedVsLastMonth = Math.max(0, previousMonthExpense - expense);
	}

	public int getYear() {
		return year;
	}

	public int getMonth() {
		return month;
	}

	public long getCarryOver() {
		return carryOver;
	}

	public long getIncome() {
		return income;
	}

	public long getExpense() {
		return expense;
	}

	public long getMonthNet() {
		return monthNet;
	}

	public long getBalance() {
		return balance;
	}

	public long getCount() {
		return count;
	}

	public long getPreviousMonthExpense() {
		return previousMonthExpense;
	}

	public long getSavedVsLastMonth() {
		return savedVsLastMonth;
	}
}
