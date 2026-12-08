package com.spendly.service;

import com.spendly.dao.BudgetDao;
import com.spendly.dao.CategoryDao;
import com.spendly.model.Budget;
import com.spendly.model.Category;
import com.spendly.util.SessionContext;
import com.spendly.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class BudgetService {
    private final BudgetDao budgetDao = new BudgetDao();
    private final CategoryDao categoryDao = new CategoryDao();

    public List<Budget> getBudgets(int userId, String month) throws SQLException {
        if (!ValidationUtil.isValidMonth(month)) throw new IllegalArgumentException("Invalid month.");
        return budgetDao.findByUserAndMonth(userId, month);
    }

    public void saveBudget(int userId, int categoryId, String month, BigDecimal limitAmount) throws SQLException {
        if (!ValidationUtil.isValidMonth(month)) throw new IllegalArgumentException("Invalid month.");
        if (limitAmount == null || limitAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Enter a limit greater than zero.");
        }
        Optional<Category> cat = categoryDao.findByIdForUser(categoryId, userId);
        if (cat.isEmpty() || !"expense".equals(cat.get().getType())) {
            throw new IllegalArgumentException("Choose an expense category.");
        }
        budgetDao.upsert(userId, categoryId, month, limitAmount);
        SessionContext.getInstance().notifyDataChanged();
    }

    public void deleteBudget(int userId, int budgetId) throws SQLException {
        if (!budgetDao.delete(budgetId, userId)) {
            throw new IllegalArgumentException("Budget not found.");
        }
        SessionContext.getInstance().notifyDataChanged();
    }
}
