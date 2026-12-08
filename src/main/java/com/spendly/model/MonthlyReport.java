package com.spendly.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class MonthlyReport {
    public record MonthSeries(String month, BigDecimal income, BigDecimal expense) {}

    private String month;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal net;
    private String topCategory;
    private BigDecimal avgDaily;
    private Map<String, BigDecimal> categories;
    private List<MonthSeries> sixMonthSeries;

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public BigDecimal getIncome() { return income; }
    public void setIncome(BigDecimal income) { this.income = income; }

    public BigDecimal getExpense() { return expense; }
    public void setExpense(BigDecimal expense) { this.expense = expense; }

    public BigDecimal getNet() { return net; }
    public void setNet(BigDecimal net) { this.net = net; }

    public String getTopCategory() { return topCategory; }
    public void setTopCategory(String topCategory) { this.topCategory = topCategory; }

    public BigDecimal getAvgDaily() { return avgDaily; }
    public void setAvgDaily(BigDecimal avgDaily) { this.avgDaily = avgDaily; }

    public Map<String, BigDecimal> getCategories() { return categories; }
    public void setCategories(Map<String, BigDecimal> categories) { this.categories = categories; }

    public List<MonthSeries> getSixMonthSeries() { return sixMonthSeries; }
    public void setSixMonthSeries(List<MonthSeries> sixMonthSeries) { this.sixMonthSeries = sixMonthSeries; }
}
