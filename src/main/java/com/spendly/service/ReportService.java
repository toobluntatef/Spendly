package com.spendly.service;

import com.spendly.dao.TransactionDao;
import com.spendly.model.MonthlyReport;
import com.spendly.model.Transaction;
import com.spendly.util.ValidationUtil;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ReportService {
    private final TransactionDao txnDao = new TransactionDao();
    private final TransactionService txnService = new TransactionService();

    public MonthlyReport getMonthlyReport(int userId, String month) throws SQLException {
        if (!ValidationUtil.isValidMonth(month)) throw new IllegalArgumentException("Invalid month.");
        txnService.processRecurring(userId);

        MonthlyReport report = new MonthlyReport();
        report.setMonth(month);

        BigDecimal[] incExp = txnDao.getMonthIncomeExpense(userId, month);
        BigDecimal income = incExp[0];
        BigDecimal expense = incExp[1];
        report.setIncome(income);
        report.setExpense(expense);
        report.setNet(income.subtract(expense));

        Map<String, BigDecimal> cats = txnDao.getCategoryExpensesForMonth(userId, month);
        report.setCategories(cats);
        report.setTopCategory(cats.isEmpty() ? "—" : cats.keySet().iterator().next());

        YearMonth ym = YearMonth.parse(month);
        int days = ym.equals(YearMonth.now()) ? LocalDate.now().getDayOfMonth() : ym.lengthOfMonth();
        report.setAvgDaily(days > 0 ? expense.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);

        List<MonthlyReport.MonthSeries> series = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            String mm = ym.minusMonths(i).toString();
            BigDecimal[] ie = txnDao.getMonthIncomeExpense(userId, mm);
            series.add(new MonthlyReport.MonthSeries(mm, ie[0], ie[1]));
        }
        report.setSixMonthSeries(series);
        return report;
    }

    public void exportCsv(int userId, String month, File file) throws Exception {
        if (!ValidationUtil.isValidMonth(month)) throw new IllegalArgumentException("Invalid month.");
        List<Transaction> rows = txnDao.findByMonthForExport(userId, month);
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF'); // UTF-8 BOM for Excel
            writer.write("Date,Type,Category,Amount,Payment method,Note\n");
            for (Transaction t : rows) {
                String note = t.getNote() == null ? "" : t.getNote();
                if (!note.isEmpty() && "=+-@".indexOf(note.charAt(0)) >= 0) {
                    note = "'" + note;
                }
                writer.write(csvCell(t.getTxnDate()) + "," +
                        csvCell(t.getType()) + "," +
                        csvCell(t.getCategoryName() == null ? "" : t.getCategoryName()) + "," +
                        csvCell(t.getAmount().toPlainString()) + "," +
                        csvCell(t.getPaymentMethod()) + "," +
                        csvCell(note) + "\n");
            }
        }
    }

    private String csvCell(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
