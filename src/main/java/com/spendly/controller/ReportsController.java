package com.spendly.controller;

import com.spendly.App;
import com.spendly.model.MonthlyReport;
import com.spendly.service.ReportService;
import com.spendly.util.AlertUtil;
import com.spendly.util.CurrencyUtil;
import com.spendly.util.SessionContext;
import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.YearMonth;

public class ReportsController {
    @FXML private VBox reportRoot;
    @FXML private TextField monthField;
    @FXML private Label incomeLabel, expenseLabel, netLabel, topCatLabel, avgDailyLabel;
    @FXML private BarChart<String, Number> sixMonthChart;

    private final ReportService reportService = new ReportService();

    @FXML
    public void initialize() {
        monthField.setText(YearMonth.now().toString());
        loadReport();
    }

    @FXML
    private void loadReport() {
        try {
            MonthlyReport r = reportService.getMonthlyReport(
                    SessionContext.getInstance().getCurrentUserId(), monthField.getText().trim());
            incomeLabel.setText(CurrencyUtil.format(r.getIncome()));
            expenseLabel.setText(CurrencyUtil.format(r.getExpense()));
            netLabel.setText(CurrencyUtil.format(r.getNet()));
            topCatLabel.setText(r.getTopCategory());
            avgDailyLabel.setText(CurrencyUtil.format(r.getAvgDaily()));

            XYChart.Series<String, Number> incSeries = new XYChart.Series<>();
            incSeries.setName("Income");
            XYChart.Series<String, Number> expSeries = new XYChart.Series<>();
            expSeries.setName("Expense");

            for (MonthlyReport.MonthSeries ms : r.getSixMonthSeries()) {
                incSeries.getData().add(new XYChart.Data<>(ms.month(), ms.income()));
                expSeries.getData().add(new XYChart.Data<>(ms.month(), ms.expense()));
            }
            sixMonthChart.getData().setAll(incSeries, expSeries);
        } catch (Exception e) {
            AlertUtil.showError("Report Error", e.getMessage());
        }
    }

    @FXML
    private void exportCsv() {
        try {
            String month = monthField.getText().trim();
            FileChooser fc = new FileChooser();
            fc.setTitle("Export Monthly Report CSV");
            fc.setInitialFileName("spendly-" + month + ".csv");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            File file = fc.showSaveDialog(App.getPrimaryStage());
            if (file != null) {
                reportService.exportCsv(SessionContext.getInstance().getCurrentUserId(), month, file);
                AlertUtil.showInfo("Export Complete", "Saved CSV report to:\n" + file.getAbsolutePath());
            }
        } catch (Exception e) {
            AlertUtil.showError("Export Error", e.getMessage());
        }
    }

    @FXML
    private void printReport() {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(App.getPrimaryStage())) {
            if (job.printPage(reportRoot)) {
                job.endJob();
            }
        }
    }
}
