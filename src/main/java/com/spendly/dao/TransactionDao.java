package com.spendly.dao;

import com.spendly.db.DatabaseManager;
import com.spendly.model.Transaction;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class TransactionDao {
    private Connection conn() throws SQLException {
        return DatabaseManager.getInstance().getConnection();
    }

    public void create(Transaction t) throws SQLException {
        String sql = """
            INSERT INTO transactions (user_id, category_id, type, amount, txn_date, note, payment_method, is_recurring, parent_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getUserId());
            if (t.getCategoryId() == null) ps.setNull(2, Types.INTEGER);
            else ps.setInt(2, t.getCategoryId());
            ps.setString(3, t.getType());
            ps.setBigDecimal(4, t.getAmount());
            ps.setString(5, t.getTxnDate());
            ps.setString(6, t.getNote());
            ps.setString(7, t.getPaymentMethod());
            ps.setInt(8, t.isRecurring() ? 1 : 0);
            if (t.getParentId() == null) ps.setNull(9, Types.INTEGER);
            else ps.setInt(9, t.getParentId());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) t.setTxnId(rs.getInt(1));
            }
        }
    }

    public boolean update(Transaction t) throws SQLException {
        String sql = """
            UPDATE transactions
            SET category_id = ?, type = ?, amount = ?, txn_date = ?, note = ?, payment_method = ?, is_recurring = ?
            WHERE txn_id = ? AND user_id = ?
            """;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (t.getCategoryId() == null) ps.setNull(1, Types.INTEGER);
            else ps.setInt(1, t.getCategoryId());
            ps.setString(2, t.getType());
            ps.setBigDecimal(3, t.getAmount());
            ps.setString(4, t.getTxnDate());
            ps.setString(5, t.getNote());
            ps.setString(6, t.getPaymentMethod());
            ps.setInt(7, t.isRecurring() ? 1 : 0);
            ps.setInt(8, t.getTxnId());
            ps.setInt(9, t.getUserId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int txnId, int userId) throws SQLException {
        String sql = "DELETE FROM transactions WHERE txn_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, txnId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<Transaction> findRecurringRoots(int userId) throws SQLException {
        String sql = "SELECT t.*, c.name AS category_name FROM transactions t LEFT JOIN categories c ON c.category_id = t.category_id WHERE t.user_id = ? AND t.is_recurring = 1 AND t.parent_id IS NULL";
        List<Transaction> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public boolean existsRecurringChild(int parentId, String date) throws SQLException {
        String sql = "SELECT 1 FROM transactions WHERE parent_id = ? AND txn_date = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, parentId);
            ps.setString(2, date);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Transaction> search(int userId, String keyword, Integer categoryId, String type,
                                    String fromDate, String toDate, BigDecimal minAmount, BigDecimal maxAmount,
                                    String sortBy, String sortDir, int limit, int offset) throws SQLException {
        StringBuilder where = new StringBuilder("t.user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        appendFilters(where, params, keyword, categoryId, type, fromDate, toDate, minAmount, maxAmount);

        String sortCol = switch (sortBy == null ? "date" : sortBy) {
            case "amount" -> "t.amount";
            case "category" -> "c.name";
            default -> "t.txn_date";
        };
        String dir = "ASC".equalsIgnoreCase(sortDir) ? "ASC" : "DESC";

        String sql = "SELECT t.*, c.name AS category_name FROM transactions t " +
                "LEFT JOIN categories c ON c.category_id = t.category_id " +
                "WHERE " + where + " ORDER BY " + sortCol + " " + dir + ", t.txn_id DESC LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);

        List<Transaction> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public int countSearch(int userId, String keyword, Integer categoryId, String type,
                           String fromDate, String toDate, BigDecimal minAmount, BigDecimal maxAmount) throws SQLException {
        StringBuilder where = new StringBuilder("t.user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        appendFilters(where, params, keyword, categoryId, type, fromDate, toDate, minAmount, maxAmount);

        String sql = "SELECT COUNT(*) FROM transactions t LEFT JOIN categories c ON c.category_id = t.category_id WHERE " + where;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public List<Transaction> findRecent(int userId, int limit) throws SQLException {
        String sql = "SELECT t.*, c.name AS category_name FROM transactions t LEFT JOIN categories c ON c.category_id = t.category_id WHERE t.user_id = ? ORDER BY t.txn_date DESC, t.txn_id DESC LIMIT ?";
        List<Transaction> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public BigDecimal getBalance(int userId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE -amount END), 0) FROM transactions WHERE user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    public BigDecimal[] getMonthIncomeExpense(int userId, String month) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE 0 END), 0),
                   COALESCE(SUM(CASE WHEN type = 'expense' THEN amount ELSE 0 END), 0)
            FROM transactions WHERE user_id = ? AND substr(txn_date, 1, 7) = ?
            """;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new BigDecimal[]{rs.getBigDecimal(1), rs.getBigDecimal(2)};
                }
                return new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO};
            }
        }
    }

    public Map<String, BigDecimal> getDailyExpensesSince(int userId, String startDate) throws SQLException {
        String sql = "SELECT txn_date, SUM(amount) AS total FROM transactions WHERE user_id = ? AND type = 'expense' AND txn_date >= ? GROUP BY txn_date";
        Map<String, BigDecimal> map = new HashMap<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, startDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("txn_date"), rs.getBigDecimal("total"));
                }
            }
        }
        return map;
    }

    public Map<String, BigDecimal> getCategoryExpensesForMonth(int userId, String month) throws SQLException {
        String sql = """
            SELECT COALESCE(c.name, 'Uncategorised') AS name, SUM(t.amount) AS total
            FROM transactions t LEFT JOIN categories c ON c.category_id = t.category_id
            WHERE t.user_id = ? AND t.type = 'expense' AND substr(t.txn_date, 1, 7) = ?
            GROUP BY COALESCE(c.name, 'Uncategorised') ORDER BY total DESC
            """;
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("name"), rs.getBigDecimal("total"));
                }
            }
        }
        return map;
    }

    public List<Transaction> findByMonthForExport(int userId, String month) throws SQLException {
        String sql = """
            SELECT t.*, c.name AS category_name
            FROM transactions t LEFT JOIN categories c ON c.category_id = t.category_id
            WHERE t.user_id = ? AND substr(t.txn_date, 1, 7) = ?
            ORDER BY t.txn_date, t.txn_id
            """;
        List<Transaction> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public int countAllTransactions() throws SQLException {
        try (Connection c = conn(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM transactions")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private void appendFilters(StringBuilder where, List<Object> params, String keyword, Integer categoryId, String type,
                               String fromDate, String toDate, BigDecimal minAmount, BigDecimal maxAmount) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            where.append(" AND (t.note LIKE ? OR c.name LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            where.append(" AND t.category_id = ?");
            params.add(categoryId);
        }
        if ("income".equals(type) || "expense".equals(type)) {
            where.append(" AND t.type = ?");
            params.add(type);
        }
        if (fromDate != null && !fromDate.isEmpty()) {
            where.append(" AND t.txn_date >= ?");
            params.add(fromDate);
        }
        if (toDate != null && !toDate.isEmpty()) {
            where.append(" AND t.txn_date <= ?");
            params.add(toDate);
        }
        if (minAmount != null) {
            where.append(" AND t.amount >= ?");
            params.add(minAmount);
        }
        if (maxAmount != null) {
            where.append(" AND t.amount <= ?");
            params.add(maxAmount);
        }
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            if (p instanceof BigDecimal bd) ps.setBigDecimal(i + 1, bd);
            else if (p instanceof Integer in) ps.setInt(i + 1, in);
            else ps.setString(i + 1, String.valueOf(p));
        }
    }

    private Transaction map(ResultSet rs) throws SQLException {
        Transaction t = new Transaction();
        t.setTxnId(rs.getInt("txn_id"));
        t.setUserId(rs.getInt("user_id"));
        int cid = rs.getInt("category_id");
        t.setCategoryId(rs.wasNull() ? null : cid);
        t.setCategoryName(rs.getString("category_name"));
        t.setType(rs.getString("type"));
        t.setAmount(rs.getBigDecimal("amount"));
        t.setTxnDate(rs.getString("txn_date"));
        t.setNote(rs.getString("note"));
        t.setPaymentMethod(rs.getString("payment_method"));
        t.setRecurring(rs.getInt("is_recurring") == 1);
        int pid = rs.getInt("parent_id");
        t.setParentId(rs.wasNull() ? null : pid);
        return t;
    }
}
