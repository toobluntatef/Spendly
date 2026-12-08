package com.spendly.dao;

import com.spendly.db.DatabaseManager;
import com.spendly.model.Goal;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GoalDao {
    private Connection conn() throws SQLException {
        return DatabaseManager.getInstance().getConnection();
    }

    public List<Goal> findByUser(int userId) throws SQLException {
        String sql = "SELECT goal_id, user_id, title, target_amount, saved_amount, target_date FROM goals WHERE user_id = ? ORDER BY goal_id DESC";
        List<Goal> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public Optional<Goal> findById(int goalId, int userId) throws SQLException {
        String sql = "SELECT goal_id, user_id, title, target_amount, saved_amount, target_date FROM goals WHERE goal_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, goalId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public void create(int userId, String title, BigDecimal targetAmount, String targetDate) throws SQLException {
        String sql = "INSERT INTO goals (user_id, title, target_amount, target_date) VALUES (?, ?, ?, ?)";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, title);
            ps.setBigDecimal(3, targetAmount);
            if (targetDate == null || targetDate.isEmpty()) ps.setNull(4, Types.VARCHAR);
            else ps.setString(4, targetDate);
            ps.executeUpdate();
        }
    }

    public void update(int goalId, int userId, String title, BigDecimal targetAmount, String targetDate) throws SQLException {
        String sql = "UPDATE goals SET title = ?, target_amount = ?, target_date = ? WHERE goal_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setBigDecimal(2, targetAmount);
            if (targetDate == null || targetDate.isEmpty()) ps.setNull(3, Types.VARCHAR);
            else ps.setString(3, targetDate);
            ps.setInt(4, goalId);
            ps.setInt(5, userId);
            ps.executeUpdate();
        }
    }

    public void updateSavedAmount(int goalId, int userId, BigDecimal savedAmount) throws SQLException {
        String sql = "UPDATE goals SET saved_amount = ? WHERE goal_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, savedAmount);
            ps.setInt(2, goalId);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    public boolean delete(int goalId, int userId) throws SQLException {
        String sql = "DELETE FROM goals WHERE goal_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, goalId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private Goal map(ResultSet rs) throws SQLException {
        Goal g = new Goal();
        g.setGoalId(rs.getInt("goal_id"));
        g.setUserId(rs.getInt("user_id"));
        g.setTitle(rs.getString("title"));
        g.setTargetAmount(rs.getBigDecimal("target_amount"));
        g.setSavedAmount(rs.getBigDecimal("saved_amount"));
        g.setTargetDate(rs.getString("target_date"));
        return g;
    }
}
