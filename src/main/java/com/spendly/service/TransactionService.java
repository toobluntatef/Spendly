package com.spendly.service;

import com.spendly.dao.BudgetDao;
import com.spendly.dao.CategoryDao;
import com.spendly.dao.TransactionDao;
import com.spendly.model.Budget;
import com.spendly.model.Category;
import com.spendly.model.DashboardSummary;
import com.spendly.model.Transaction;
import com.spendly.util.SessionContext;
import com.spendly.util.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class TransactionService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999");
    private final TransactionDao txnDao = new TransactionDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final BudgetDao budgetDao = new BudgetDao();

    public void processRecurring(int userId) throws SQLException {
        LocalDate today = LocalDate.now();
        for (Transaction root : txnDao.findRecurringRoots(userId)) {
            LocalDate orig = LocalDate.parse(root.getTxnDate());
            int day = orig.getDayOfMonth();
            YearMonth cur = YearMonth.from(orig).plusMonths(1);
            YearMonth todayYm = YearMonth.from(today);
            while (!cur.isAfter(todayYm)) {
                int dom = Math.min(day, cur.lengthOfMonth());
                LocalDate targetDate = cur.atDay(dom);
                if (!targetDate.isAfter(today)) {
                    String dateStr = targetDate.toString();
                    if (!txnDao.existsRecurringChild(root.getTxnId(), dateStr)) {
                        Transaction copy = new Transaction();
                        copy.setUserId(userId);
                        copy.setCategoryId(root.getCategoryId());
                        copy.setType(root.getType());
                        copy.setAmount(root.getAmount());
                        copy.setTxnDate(dateStr);
                        copy.setNote(root.getNote());
                        copy.setPaymentMethod(root.getPaymentMethod());
                        copy.setRecurring(false);
                        copy.setParentId(root.getTxnId());
                        txnDao.create(copy);
                    }
                }
                cur = cur.plusMonths(1);
            }
        }
    }

    public Optional<Budget> saveTransaction(Transaction t) throws SQLException {
        validate(t);
        if (t.getTxnId() == 0) {
            txnDao.create(t);
        } else {
            if (!txnDao.update(t)) {
                throw new IllegalArgumentException("Transaction not found.");
            }
        }
        SessionContext.getInstance().notifyDataChanged();

        if ("expense".equals(t.getType()) && t.getCategoryId() != null) {
            String month = t.getTxnDate().substring(0, 7);
            Optional<Budget> status = budgetDao.findStatus(t.getUserId(), t.getCategoryId(), month);
            if (status.isPresent() && status.get().getPercent() >= 80) {
                return status;
            }
        }
        return Optional.empty();
    }

    public void deleteTransaction(int userId, int txnId) throws SQLException {
        if (!txnDao.delete(txnId, userId)) {
            throw new IllegalArgumentException("Transaction not found.");
        }
        SessionContext.getInstance().notifyDataChanged();
    }

    public List<Transaction> search(int userId, String keyword, Integer categoryId, String type,
                                    String fromDate, String toDate, BigDecimal minAmount, BigDecimal maxAmount,
                                    String sortBy, String sortDir, int page, int perPage) throws SQLException {
        processRecurring(userId);
        int offset = (Math.max(1, page) - 1) * perPage;
        return txnDao.search(userId, keyword, categoryId, type, fromDate, toDate, minAmount, maxAmount, sortBy, sortDir, perPage, offset);
    }

    public int countSearch(int userId, String keyword, Integer categoryId, String type,
                           String fromDate, String toDate, BigDecimal minAmount, BigDecimal maxAmount) throws SQLException {
        return txnDao.countSearch(userId, keyword, categoryId, type, fromDate, toDate, minAmount, maxAmount);
    }

    public DashboardSummary getDashboardSummary(int userId) throws SQLException {
        processRecurring(userId);
        String month = YearMonth.now().toString();
        DashboardSummary summary = new DashboardSummary();
        summary.setBalance(txnDao.getBalance(userId));

        BigDecimal[] incExp = txnDao.getMonthIncomeExpense(userId, month);
        BigDecimal income = incExp[0];
        BigDecimal expense = incExp[1];
        summary.setMonthIncome(income);
        summary.setMonthExpense(expense);

        int rate = income.compareTo(BigDecimal.ZERO) > 0
                ? income.subtract(expense).multiply(BigDecimal.valueOf(100))
                .divide(income, 0, RoundingMode.HALF_UP).intValue()
                : 0;
        summary.setSavingsRate(rate);

        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(29);
        Map<String, BigDecimal> raw = txnDao.getDailyExpensesSince(userId, start.toString());
        Map<String, BigDecimal> trend = new LinkedHashMap<>();
        for (int i = 29; i >= 0; i--) {
            String d = today.minusDays(i).toString();
            trend.put(d, raw.getOrDefault(d, BigDecimal.ZERO));
        }
        summary.setDailyTrend(trend);
        summary.setCategorySplit(txnDao.getCategoryExpensesForMonth(userId, month));
        summary.setRecentTransactions(txnDao.findRecent(userId, 6));

        List<Budget> alerts = new ArrayList<>();
        for (Budget b : budgetDao.findByUserAndMonth(userId, month)) {
            if (b.getPercent() >= 80) alerts.add(b);
        }
        summary.setBudgetAlerts(alerts);
        return summary;
    }

    private void validate(Transaction t) throws SQLException {
        if (!"income".equals(t.getType()) && !"expense".equals(t.getType())) {
            t.setType("expense");
        }
        if (t.getAmount() == null || t.getAmount().compareTo(BigDecimal.ZERO) <= 0 || t.getAmount().compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Enter an amount greater than zero.");
        }
        t.setAmount(t.getAmount().setScale(2, RoundingMode.HALF_UP));
        if (!ValidationUtil.isValidDate(t.getTxnDate())) {
            throw new IllegalArgumentException("Enter a valid date.");
        }
        if (t.getCategoryId() == null) {
            throw new IllegalArgumentException("Choose a category.");
        }
        Category cat = categoryDao.findByIdForUser(t.getCategoryId(), t.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Choose a category."));
        if (!cat.getType().equals(t.getType())) {
            throw new IllegalArgumentException("That category does not match the transaction type.");
        }
        t.setNote(ValidationUtil.clean(t.getNote(), 255));
        String pay = ValidationUtil.clean(t.getPaymentMethod(), 30);
        t.setPaymentMethod(pay.isEmpty() ? "Cash" : pay);
    }
}
