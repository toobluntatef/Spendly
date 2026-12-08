package com.spendly.service;

import com.spendly.dao.GoalDao;
import com.spendly.model.Goal;
import com.spendly.util.SessionContext;
import com.spendly.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class GoalService {
    private final GoalDao goalDao = new GoalDao();

    public List<Goal> getGoals(int userId) throws SQLException {
        return goalDao.findByUser(userId);
    }

    public void createGoal(int userId, String title, BigDecimal targetAmount, String targetDate) throws SQLException {
        String cleanTitle = ValidationUtil.clean(title, 100);
        if (cleanTitle.isEmpty()) throw new IllegalArgumentException("Give your goal a title.");
        if (targetAmount == null || targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Target must be greater than zero.");
        }
        if (targetDate != null && !targetDate.isEmpty() && !ValidationUtil.isValidDate(targetDate)) {
            throw new IllegalArgumentException("Invalid target date.");
        }
        goalDao.create(userId, cleanTitle, targetAmount, targetDate);
        SessionContext.getInstance().notifyDataChanged();
    }

    public void updateGoal(int userId, int goalId, String title, BigDecimal targetAmount, String targetDate) throws SQLException {
        String cleanTitle = ValidationUtil.clean(title, 100);
        if (cleanTitle.isEmpty() || targetAmount == null || targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Title and a positive target are required.");
        }
        if (targetDate != null && !targetDate.isEmpty() && !ValidationUtil.isValidDate(targetDate)) {
            throw new IllegalArgumentException("Invalid target date.");
        }
        if (goalDao.findById(goalId, userId).isEmpty()) {
            throw new IllegalArgumentException("Goal not found.");
        }
        goalDao.update(goalId, userId, cleanTitle, targetAmount, targetDate);
        SessionContext.getInstance().notifyDataChanged();
    }

    public void adjustMoney(int userId, int goalId, BigDecimal delta) throws SQLException {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("Enter an amount.");
        }
        Goal goal = goalDao.findById(goalId, userId).orElseThrow(() -> new IllegalArgumentException("Goal not found."));
        BigDecimal next = goal.getSavedAmount().add(delta);
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("You cannot withdraw more than has been saved.");
        }
        goalDao.updateSavedAmount(goalId, userId, next);
        SessionContext.getInstance().notifyDataChanged();
    }

    public void deleteGoal(int userId, int goalId) throws SQLException {
        if (!goalDao.delete(goalId, userId)) {
            throw new IllegalArgumentException("Goal not found.");
        }
        SessionContext.getInstance().notifyDataChanged();
    }
}
