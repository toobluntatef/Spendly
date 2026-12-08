package com.spendly.db;

import org.mindrot.jbcrypt.BCrypt;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Singleton database manager for SQLite connection and initial schema/seed setup.
 */
public final class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:spendly.db";
    private static DatabaseManager instance;

    private DatabaseManager() {
        initializeDatabase();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    private void initializeDatabase() {
        try (Connection conn = getConnection()) {
            executeSchema(conn);
            seedDefaultCategories(conn);
            seedDefaultAdmin(conn);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize SQLite database", e);
        }
    }

    private void executeSchema(Connection conn) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("Missing /db/schema.sql resource");
            }
            String sql = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));
            try (Statement st = conn.createStatement()) {
                for (String stmt : sql.split(";")) {
                    String trimmed = stmt.trim();
                    if (!trimmed.isEmpty()) {
                        st.execute(trimmed);
                    }
                }
            }
        }
    }

    private void seedDefaultCategories(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM categories WHERE user_id IS NULL")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        String[][] defaults = {
                {"Food", "expense"}, {"Transport", "expense"}, {"Education", "expense"},
                {"Bills", "expense"}, {"Shopping", "expense"}, {"Health", "expense"},
                {"Entertainment", "expense"}, {"Other", "expense"},
                {"Allowance", "income"}, {"Salary", "income"}, {"Part-time", "income"},
                {"Tuition Income", "income"}, {"Other Income", "income"}
        };
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO categories (user_id, name, type) VALUES (NULL, ?, ?)")) {
            for (String[] cat : defaults) {
                ps.setString(1, cat[0]);
                ps.setString(2, cat[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void seedDefaultAdmin(Connection conn) throws SQLException {
        try (PreparedStatement chk = conn.prepareStatement("SELECT 1 FROM users WHERE email = ?")) {
            chk.setString(1, "admin@spendly.test");
            try (ResultSet rs = chk.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        String hash = BCrypt.hashpw("Admin@123", BCrypt.gensalt(10));
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO users (name, email, password_hash, role, status) VALUES (?, ?, ?, 'admin', 'active')")) {
            ps.setString(1, "Administrator");
            ps.setString(2, "admin@spendly.test");
            ps.setString(3, hash);
            ps.executeUpdate();
        }
    }
}
