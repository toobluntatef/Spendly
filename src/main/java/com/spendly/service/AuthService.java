package com.spendly.service;

import com.spendly.dao.UserDao;
import com.spendly.model.User;
import com.spendly.util.SessionContext;
import com.spendly.util.ValidationUtil;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.Optional;

public class AuthService {
    private final UserDao userDao = new UserDao();

    public User login(String email, String password) throws Exception {
        String cleanEmail = ValidationUtil.clean(email, 150).toLowerCase();
        Optional<User> opt = userDao.findByEmail(cleanEmail);
        if (opt.isEmpty() || !BCrypt.checkpw(password == null ? "" : password, opt.get().getPasswordHash())) {
            throw new IllegalArgumentException("Incorrect email or password.");
        }
        User user = opt.get();
        if (!user.isActive()) {
            throw new IllegalStateException("This account has been deactivated. Contact the administrator.");
        }
        userDao.updateLastLogin(user.getUserId());
        SessionContext.getInstance().setCurrentUser(user);
        return user;
    }

    public User register(String name, String email, String password, String confirm) throws Exception {
        String cleanName = ValidationUtil.clean(name, 100);
        String cleanEmail = ValidationUtil.clean(email, 150).toLowerCase();
        if (cleanName.length() < 2) throw new IllegalArgumentException("Please enter your name.");
        if (!ValidationUtil.isValidEmail(cleanEmail)) throw new IllegalArgumentException("Please enter a valid email address.");
        if (password == null || password.length() < 8) throw new IllegalArgumentException("Password must be at least 8 characters.");
        if (!password.equals(confirm)) throw new IllegalArgumentException("Passwords do not match.");
        if (userDao.findByEmail(cleanEmail).isPresent()) throw new IllegalArgumentException("That email is already registered.");

        String hash = BCrypt.hashpw(password, BCrypt.gensalt(10));
        int uid = userDao.create(cleanName, cleanEmail, hash);
        User user = userDao.findById(uid).orElseThrow();
        SessionContext.getInstance().setCurrentUser(user);
        return user;
    }

    public void updateProfile(int userId, String name, String email) throws SQLException {
        String cleanName = ValidationUtil.clean(name, 100);
        String cleanEmail = ValidationUtil.clean(email, 150).toLowerCase();
        if (cleanName.length() < 2) throw new IllegalArgumentException("Please enter your name.");
        if (!ValidationUtil.isValidEmail(cleanEmail)) throw new IllegalArgumentException("Please enter a valid email address.");
        if (userDao.existsByEmail(cleanEmail, userId)) throw new IllegalArgumentException("That email is used by another account.");

        userDao.updateProfile(userId, cleanName, cleanEmail);
        User current = SessionContext.getInstance().getCurrentUser();
        if (current != null && current.getUserId() == userId) {
            current.setName(cleanName);
            current.setEmail(cleanEmail);
        }
    }

    public void changePassword(int userId, String currentPassword, String newPassword, String confirm) throws SQLException {
        if (newPassword == null || newPassword.length() < 8) throw new IllegalArgumentException("New password must be at least 8 characters.");
        if (!newPassword.equals(confirm)) throw new IllegalArgumentException("New passwords do not match.");
        User user = userDao.findById(userId).orElseThrow(() -> new IllegalStateException("User not found."));
        if (!BCrypt.checkpw(currentPassword == null ? "" : currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        userDao.updatePassword(userId, BCrypt.hashpw(newPassword, BCrypt.gensalt(10)));
    }
}
