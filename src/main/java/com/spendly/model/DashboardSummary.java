package com.spendly.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardSummary {
    private BigDecimal balance;
    private BigDecimal monthIncome;
    private BigDecimal monthExpense;
    private int savingsRate;
    private Map<String, BigDecimal> dailyTrend;
    private Map<String, BigDecimal> categorySplit;
    private List<Transaction> recentTransactions;
    private List<Budget> budgetAlerts;

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public BigDecimal getMonthIncome() { return monthIncome; }
    public void setMonthIncome(BigDecimal monthIncome) { this.monthIncome = monthIncome; }

    public BigDecimal getMonthExpense() { return monthExpense; }
    public void setMonthExpense(BigDecimal monthExpense) { this.monthExpense = monthExpense; }

    public int getSavingsRate() { return savingsRate; }
    public void setSavingsRate(int savingsRate) { this.savingsRate = savingsRate; }

    public Map<String, BigDecimal> getDailyTrend() { return dailyTrend; }
    public void setDailyTrend(Map<String, BigDecimal> dailyTrend) { this.dailyTrend = dailyTrend; }

    public Map<String, BigDecimal> getCategorySplit() { return categorySplit; }
    public void setCategorySplit(Map<String, BigDecimal> categorySplit) { this.categorySplit = categorySplit; }

    public List<Transaction> getRecentTransactions() { return recentTransactions; }
    public void setRecentTransactions(List<Transaction> recentTransactions) { this.recentTransactions = recentTransactions; }

    public List<Budget> getBudgetAlerts() { return budgetAlerts; }
    public void setBudgetAlerts(List<Budget> budgetAlerts) { this.budgetAlerts = budgetAlerts; }
}
