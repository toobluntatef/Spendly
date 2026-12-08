package com.spendly.dao;

import com.spendly.db.DatabaseManager;
import com.spendly.model.Budget;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BudgetDao {
    private Connection conn() throws SQLException {
        return DatabaseManager.getInstance().getConnection();
    }

    public List<Budget> findByUserAndMonth(int userId, String month) throws SQLException {
        String sql = """
            SELECT b.budget_id, b.user_id, b.category_id, c.name AS category_name, b.month, b.limit_amount,
                   COALESCE((SELECT SUM(t.amount) FROM transactions t
                             WHERE t.user_id = b.user_id AND t.category_id = b.category_id
                               AND t.type = 'expense' AND substr(t.txn_date, 1, 7) = b.month), 0) AS spent
            FROM budgets b
            JOIN categories c ON c.category_id = b.category_id
            WHERE b.user_id = ? AND b.month = ?
            ORDER BY c.name
            """;
        List<Budget> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Budget b = new Budget();
                    b.setBudgetId(rs.getInt("budget_id"));
                    b.setUserId(rs.getInt("user_id"));
                    b.setCategoryId(rs.getInt("category_id"));
                    b.setCategoryName(rs.getString("category_name"));
                    b.setMonth(rs.getString("month"));
                    BigDecimal limit = rs.getBigDecimal("limit_amount");
                    BigDecimal spent = rs.getBigDecimal("spent");
                    b.setLimitAmount(limit);
                    b.setSpentAmount(spent);
                    int pct = limit.compareTo(BigDecimal.ZERO) > 0
                            ? spent.multiply(BigDecimal.valueOf(100)).divide(limit, 0, RoundingMode.HALF_UP).intValue()
                            : 0;
                    b.setPercent(pct);
                    list.add(b);
                }
            }
        }
        return list;
    }

    public Optional<Budget> findStatus(int userId, int categoryId, String month) throws SQLException {
        String sql = """
            SELECT b.budget_id, b.user_id, b.category_id, c.name AS category_name, b.month, b.limit_amount,
                   COALESCE((SELECT SUM(t.amount) FROM transactions t
                             WHERE t.user_id = b.user_id AND t.category_id = b.category_id
                               AND t.type = 'expense' AND substr(t.txn_date, 1, 7) = b.month), 0) AS spent
            FROM budgets b
            JOIN categories c ON c.category_id = b.category_id
            WHERE b.user_id = ? AND b.category_id = ? AND b.month = ?
            """;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, categoryId);
            ps.setString(3, month);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Budget b = new Budget();
                b.setBudgetId(rs.getInt("budget_id"));
                b.setUserId(rs.getInt("user_id"));
                b.setCategoryId(rs.getInt("category_id"));
                b.setCategoryName(rs.getString("category_name"));
                b.setMonth(rs.getString("month"));
                BigDecimal limit = rs.getBigDecimal("limit_amount");
                BigDecimal spent = rs.getBigDecimal("spent");
                b.setLimitAmount(limit);
                b.setSpentAmount(spent);
                int pct = limit.compareTo(BigDecimal.ZERO) > 0
                        ? spent.multiply(BigDecimal.valueOf(100)).divide(limit, 0, RoundingMode.HALF_UP).intValue()
                        : 0;
                b.setPercent(pct);
                return Optional.of(b);
            }
        }
    }

    public void upsert(int userId, int categoryId, String month, BigDecimal limitAmount) throws SQLException {
        String sql = """
            INSERT INTO budgets (user_id, category_id, month, limit_amount)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(user_id, category_id, month) DO UPDATE SET limit_amount = excluded.limit_amount
            """;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, categoryId);
            ps.setString(3, month);
            ps.setBigDecimal(4, limitAmount);
            ps.executeUpdate();
        }
    }

    public boolean delete(int budgetId, int userId) throws SQLException {
        String sql = "DELETE FROM budgets WHERE budget_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, budgetId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }
}
