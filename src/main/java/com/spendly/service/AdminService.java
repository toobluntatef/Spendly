package com.spendly.service;

import com.spendly.dao.CategoryDao;
import com.spendly.dao.TransactionDao;
import com.spendly.dao.UserDao;
import com.spendly.model.Category;
import com.spendly.model.User;
import com.spendly.util.ValidationUtil;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.List;

public class AdminService {
    private final UserDao userDao = new UserDao();
    private final TransactionDao txnDao = new TransactionDao();
    private final CategoryDao categoryDao = new CategoryDao();

    public record Stats(int users, int activeToday, int transactions) {}

    public Stats getStats() throws SQLException {
        return new Stats(userDao.countRegularUsers(), userDao.countActiveToday(), txnDao.countAllTransactions());
    }

    public List<User> searchUsers(String query) throws SQLException {
        return userDao.searchUsers(query);
    }

    public void setUserStatus(int adminId, int targetUserId, String status) throws SQLException {
        if (adminId == targetUserId) throw new IllegalArgumentException("You cannot change your own status.");
        userDao.findById(targetUserId).orElseThrow(() -> new IllegalArgumentException("User not found."));
        String cleanStatus = "inactive".equalsIgnoreCase(status) ? "inactive" : "active";
        userDao.updateStatus(targetUserId, cleanStatus);
    }

    public void resetUserPassword(int adminId, int targetUserId, String newPassword) throws SQLException {
        if (adminId == targetUserId) throw new IllegalArgumentException("Change your own password from Settings.");
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        userDao.findById(targetUserId).orElseThrow(() -> new IllegalArgumentException("User not found."));
        userDao.updatePassword(targetUserId, BCrypt.hashpw(newPassword, BCrypt.gensalt(10)));
    }

    public List<Category> getDefaultCategories() throws SQLException {
        return categoryDao.findDefaults();
    }

    public void addDefaultCategory(String name, String type) throws SQLException {
        String cleanName = ValidationUtil.clean(name, 60);
        String cleanType = "income".equals(type) ? "income" : "expense";
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Category name is required.");
        if (categoryDao.existsForUser(null, cleanName, cleanType)) {
            throw new IllegalArgumentException("That default category already exists.");
        }
        categoryDao.create(null, cleanName, cleanType);
    }

    public void renameDefaultCategory(int categoryId, String newName) throws SQLException {
        String cleanName = ValidationUtil.clean(newName, 60);
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Category name is required.");
        categoryDao.renameDefault(categoryId, cleanName);
    }

    public void deleteDefaultCategory(int categoryId) throws SQLException {
        if (!categoryDao.deleteDefault(categoryId)) {
            throw new IllegalArgumentException("Category not found.");
        }
    }
}
