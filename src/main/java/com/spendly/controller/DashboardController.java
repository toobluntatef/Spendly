package com.spendly.controller;

import com.spendly.model.Budget;
import com.spendly.model.DashboardSummary;
import com.spendly.model.Transaction;
import com.spendly.service.TransactionService;
import com.spendly.util.AlertUtil;
import com.spendly.util.CurrencyUtil;
import com.spendly.util.SessionContext;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Map;

public class DashboardController {
    @FXML private VBox alertsBox;
    @FXML private Label balanceLabel, incomeLabel, expenseLabel, rateLabel;
    @FXML private LineChart<String, Number> trendChart;
    @FXML private PieChart categoryChart;
    @FXML private TableView<Transaction> recentTable;
    @FXML private TableColumn<Transaction, String> colDate, colCategory, colNote, colType, colAmount;

    private final TransactionService txnService = new TransactionService();

    @FXML
    public void initialize() {
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTxnDate()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCategoryName() == null ? "Uncategorised" : c.getValue().getCategoryName()));
        colNote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNote()));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(CurrencyUtil.format(c.getValue().getAmount())));

        SessionContext.getInstance().addDataChangeListener(this::refresh);
        refresh();
    }

    private void refresh() {
        try {
            DashboardSummary s = txnService.getDashboardSummary(SessionContext.getInstance().getCurrentUserId());
            balanceLabel.setText(CurrencyUtil.format(s.getBalance()));
            incomeLabel.setText(CurrencyUtil.format(s.getMonthIncome()));
            expenseLabel.setText(CurrencyUtil.format(s.getMonthExpense()));
            rateLabel.setText(s.getSavingsRate() + "%");

            alertsBox.getChildren().clear();
            if (s.getBudgetAlerts().isEmpty()) {
                alertsBox.setManaged(false);
                alertsBox.setVisible(false);
            } else {
                alertsBox.setManaged(true);
                alertsBox.setVisible(true);
                for (Budget b : s.getBudgetAlerts()) {
                    boolean over = b.getPercent() >= 100;
                    Label lbl = new Label(over
                            ? "Budget exceeded for " + b.getCategoryName() + ": " + CurrencyUtil.format(b.getSpentAmount()) + " of " + CurrencyUtil.format(b.getLimitAmount()) + " (" + b.getPercent() + "%)"
                            : "Careful – you have used " + b.getPercent() + "% of your " + b.getCategoryName() + " budget.");
                    lbl.getStyleClass().add(over ? "alert-banner-danger" : "alert-banner-warn");
                    lbl.setMaxWidth(Double.MAX_VALUE);
                    alertsBox.getChildren().add(lbl);
                }
            }

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (Map.Entry<String, BigDecimal> e : s.getDailyTrend().entrySet()) {
                series.getData().add(new XYChart.Data<>(e.getKey().substring(5), e.getValue()));
            }
            trendChart.getData().setAll(series);

            var pieData = FXCollections.<PieChart.Data>observableArrayList();
            for (Map.Entry<String, BigDecimal> e : s.getCategorySplit().entrySet()) {
                pieData.add(new PieChart.Data(e.getKey(), e.getValue().doubleValue()));
            }
            categoryChart.setData(pieData);
            recentTable.setItems(FXCollections.observableArrayList(s.getRecentTransactions()));
        } catch (Exception e) {
            AlertUtil.showError("Dashboard Error", e.getMessage());
        }
    }
}
