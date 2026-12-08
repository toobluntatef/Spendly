package com.spendly.controller;

import com.spendly.model.Goal;
import com.spendly.service.GoalService;
import com.spendly.util.AlertUtil;
import com.spendly.util.CurrencyUtil;
import com.spendly.util.SessionContext;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

public class GoalsController {
    @FXML private TextField titleField, targetField;
    @FXML private DatePicker datePicker;
    @FXML private VBox goalsList;

    private final GoalService goalService = new GoalService();

    @FXML
    public void initialize() {
        SessionContext.getInstance().addDataChangeListener(this::loadGoals);
        loadGoals();
    }

    @FXML
    private void createGoal() {
        try {
            BigDecimal target = new BigDecimal(targetField.getText().trim());
            String date = datePicker.getValue() != null ? datePicker.getValue().toString() : "";
            goalService.createGoal(SessionContext.getInstance().getCurrentUserId(), titleField.getText(), target, date);
            titleField.clear();
            targetField.clear();
            datePicker.setValue(null);
        } catch (NumberFormatException e) {
            AlertUtil.showError("Invalid Target", "Please enter a valid numeric target amount.");
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    private void loadGoals() {
        try {
            int uid = SessionContext.getInstance().getCurrentUserId();
            List<Goal> list = goalService.getGoals(uid);
            goalsList.getChildren().clear();

            if (list.isEmpty()) {
                Label empty = new Label("No savings goals yet.");
                empty.getStyleClass().add("muted");
                goalsList.getChildren().add(empty);
                return;
            }

            for (Goal g : list) {
                VBox card = new VBox(8);
                card.getStyleClass().add("panel");

                HBox top = new HBox(10);
                top.setAlignment(Pos.CENTER_LEFT);
                Label title = new Label(g.getTitle() + (g.getTargetDate() != null ? " (by " + g.getTargetDate() + ")" : ""));
                title.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                double ratio = g.getTargetAmount().compareTo(BigDecimal.ZERO) > 0
                        ? g.getSavedAmount().divide(g.getTargetAmount(), 4, RoundingMode.HALF_UP).doubleValue()
                        : 0;
                Label stats = new Label(CurrencyUtil.format(g.getSavedAmount()) + " / " + CurrencyUtil.format(g.getTargetAmount())
                        + " (" + Math.round(ratio * 100) + "%)");
                stats.getStyleClass().add("green");

                Button addBtn = new Button("+ Add");
                addBtn.getStyleClass().add("btn-primary");
                addBtn.setOnAction(e -> promptAdjust(uid, g, true));

                Button withdrawBtn = new Button("Withdraw");
                withdrawBtn.getStyleClass().add("btn-ghost");
                withdrawBtn.setOnAction(e -> promptAdjust(uid, g, false));

                Button delBtn = new Button("Delete");
                delBtn.getStyleClass().add("btn-danger");
                delBtn.setOnAction(e -> {
                    if (AlertUtil.confirm("Delete Goal", "Delete goal \"" + g.getTitle() + "\"?")) {
                        try {
                            goalService.deleteGoal(uid, g.getGoalId());
                        } catch (Exception ex) {
                            AlertUtil.showError("Error", ex.getMessage());
                        }
                    }
                });

                top.getChildren().addAll(title, spacer, stats, addBtn, withdrawBtn, delBtn);

                ProgressBar bar = new ProgressBar(Math.min(1.0, Math.max(0.0, ratio)));
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.setPrefHeight(10);

                card.getChildren().addAll(top, bar);
                goalsList.getChildren().add(card);
            }
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    private void promptAdjust(int uid, Goal g, boolean isAdd) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(isAdd ? "Add Money" : "Withdraw Money");
        dialog.setHeaderText((isAdd ? "Add to " : "Withdraw from ") + g.getTitle());
        dialog.setContentText("Amount (Tk):");
        Optional<String> res = dialog.showAndWait();
        res.ifPresent(val -> {
            try {
                BigDecimal amt = new BigDecimal(val.trim());
                if (amt.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Enter a positive amount.");
                goalService.adjustMoney(uid, g.getGoalId(), isAdd ? amt : amt.negate());
            } catch (NumberFormatException e) {
                AlertUtil.showError("Invalid Amount", "Please enter a valid number.");
            } catch (Exception e) {
                AlertUtil.showError("Error", e.getMessage());
            }
        });
    }
}
