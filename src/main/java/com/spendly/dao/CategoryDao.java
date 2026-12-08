package com.spendly.dao;

import com.spendly.db.DatabaseManager;
import com.spendly.model.Category;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDao {
    private Connection conn() throws SQLException {
        return DatabaseManager.getInstance().getConnection();
    }

    public List<Category> findForUser(int userId) throws SQLException {
        String sql = "SELECT category_id, user_id, name, type FROM categories WHERE user_id IS NULL OR user_id = ? ORDER BY type, name";
        List<Category> list = new ArrayList<>();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public List<Category> findDefaults() throws SQLException {
        String sql = "SELECT category_id, user_id, name, type FROM categories WHERE user_id IS NULL ORDER BY type, name";
        List<Category> list = new ArrayList<>();
        try (Connection c = conn(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Optional<Category> findByIdForUser(int categoryId, int userId) throws SQLException {
        String sql = "SELECT category_id, user_id, name, type FROM categories WHERE category_id = ? AND (user_id IS NULL OR user_id = ?)";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsForUser(Integer userId, String name, String type) throws SQLException {
        String sql = userId == null
                ? "SELECT 1 FROM categories WHERE user_id IS NULL AND LOWER(name) = LOWER(?) AND type = ?"
                : "SELECT 1 FROM categories WHERE (user_id IS NULL OR user_id = ?) AND LOWER(name) = LOWER(?) AND type = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId == null) {
                ps.setString(1, name);
                ps.setString(2, type);
            } else {
                ps.setInt(1, userId);
                ps.setString(2, name);
                ps.setString(3, type);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void create(Integer userId, String name, String type) throws SQLException {
        String sql = "INSERT INTO categories (user_id, name, type) VALUES (?, ?, ?)";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId == null) ps.setNull(1, Types.INTEGER);
            else ps.setInt(1, userId);
            ps.setString(2, name);
            ps.setString(3, type);
            ps.executeUpdate();
        }
    }

    public void renameDefault(int categoryId, String newName) throws SQLException {
        String sql = "UPDATE categories SET name = ? WHERE category_id = ? AND user_id IS NULL";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newName);
            ps.setInt(2, categoryId);
            ps.executeUpdate();
        }
    }

    public boolean deleteUserCategory(int categoryId, int userId) throws SQLException {
        String sql = "DELETE FROM categories WHERE category_id = ? AND user_id = ?";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteDefault(int categoryId) throws SQLException {
        String sql = "DELETE FROM categories WHERE category_id = ? AND user_id IS NULL";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            return ps.executeUpdate() > 0;
        }
    }

    private Category map(ResultSet rs) throws SQLException {
        int uid = rs.getInt("user_id");
        Integer userId = rs.wasNull() ? null : uid;
        return new Category(rs.getInt("category_id"), userId, rs.getString("name"), rs.getString("type"));
    }
}
