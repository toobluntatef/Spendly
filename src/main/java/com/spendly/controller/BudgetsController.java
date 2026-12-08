package com.spendly.controller;

import com.spendly.dao.CategoryDao;
import com.spendly.model.Budget;
import com.spendly.model.Category;
import com.spendly.service.BudgetService;
import com.spendly.util.AlertUtil;
import com.spendly.util.CurrencyUtil;
import com.spendly.util.SessionContext;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public class BudgetsController {
    @FXML private TextField monthField, limitField;
    @FXML private ComboBox<Category> categoryCombo;
    @FXML private VBox budgetsList;

    private final BudgetService budgetService = new BudgetService();
    private final CategoryDao categoryDao = new CategoryDao();

    @FXML
    public void initialize() {
        monthField.setText(YearMonth.now().toString());
        try {
            List<Category> cats = categoryDao.findForUser(SessionContext.getInstance().getCurrentUserId())
                    .stream().filter(c -> "expense".equals(c.getType())).toList();
            categoryCombo.setItems(FXCollections.observableArrayList(cats));
            if (!cats.isEmpty()) categoryCombo.setValue(cats.get(0));
        } catch (Exception ignored) {}

        SessionContext.getInstance().addDataChangeListener(this::loadBudgets);
        loadBudgets();
    }

    @FXML
    private void loadBudgets() {
        try {
            int uid = SessionContext.getInstance().getCurrentUserId();
            List<Budget> list = budgetService.getBudgets(uid, monthField.getText().trim());
            budgetsList.getChildren().clear();

            if (list.isEmpty()) {
                Label empty = new Label("No budgets set for this month.");
                empty.getStyleClass().add("muted");
                budgetsList.getChildren().add(empty);
                return;
            }

            for (Budget b : list) {
                VBox card = new VBox(8);
                card.getStyleClass().add("panel");

                HBox top = new HBox(10);
                top.setAlignment(Pos.CENTER_LEFT);
                Label name = new Label(b.getCategoryName());
                name.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);
                Label stats = new Label(CurrencyUtil.format(b.getSpentAmount()) + " / " + CurrencyUtil.format(b.getLimitAmount()) + " (" + b.getPercent() + "%)");
                if (b.getPercent() >= 100) stats.getStyleClass().add("red");
                else if (b.getPercent() >= 80) stats.getStyleClass().add("yellow");

                Button del = new Button("Delete");
                del.getStyleClass().add("btn-danger");
                del.setOnAction(e -> {
                    if (AlertUtil.confirm("Delete Budget", "Delete budget for " + b.getCategoryName() + "?")) {
                        try {
                            budgetService.deleteBudget(uid, b.getBudgetId());
                        } catch (Exception ex) {
                            AlertUtil.showError("Error", ex.getMessage());
                        }
                    }
                });
                top.getChildren().addAll(name, spacer, stats, del);

                ProgressBar bar = new ProgressBar(Math.min(1.0, b.getPercent() / 100.0));
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.setPrefHeight(10);
                if (b.getPercent() >= 100) bar.getStyleClass().add("progress-danger");
                else if (b.getPercent() >= 80) bar.getStyleClass().add("progress-warn");

                card.getChildren().addAll(top, bar);
                budgetsList.getChildren().add(card);
            }
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    @FXML
    private void saveBudget() {
        try {
            Category cat = categoryCombo.getValue();
            if (cat == null) throw new IllegalArgumentException("Choose an expense category.");
            BigDecimal limit = new BigDecimal(limitField.getText().trim());
            budgetService.saveBudget(SessionContext.getInstance().getCurrentUserId(),
                    cat.getCategoryId(), monthField.getText().trim(), limit);
            limitField.clear();
        } catch (NumberFormatException e) {
            AlertUtil.showError("Invalid Limit", "Please enter a valid numeric limit.");
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }
}
