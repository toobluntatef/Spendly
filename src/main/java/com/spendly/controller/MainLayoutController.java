package com.spendly.controller;

import com.spendly.App;
import com.spendly.model.User;
import com.spendly.util.AlertUtil;
import com.spendly.util.SessionContext;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;

public class MainLayoutController {
    @FXML private Button navDashboard, navTransactions, navBudgets, navGoals, navReports, navSettings, navAdmin;
    @FXML private Label userNameLabel, userEmailLabel, pageTitleLabel;
    @FXML private Button addExpenseBtn;
    @FXML private StackPane contentPane;

    private List<Button> navButtons;

    @FXML
    public void initialize() {
        navButtons = List.of(navDashboard, navTransactions, navBudgets, navGoals, navReports, navSettings, navAdmin);
        User u = SessionContext.getInstance().getCurrentUser();
        if (u != null) {
            userNameLabel.setText(u.getName());
            userEmailLabel.setText(u.getEmail());
            if (u.isAdmin()) {
                navAdmin.setManaged(true);
                navAdmin.setVisible(true);
            }
        }
        showDashboard();
    }

    @FXML private void showDashboard() { loadView("/fxml/Dashboard.fxml", "Dashboard", navDashboard, true); }
    @FXML private void showTransactions() { loadView("/fxml/Transactions.fxml", "Transactions", navTransactions, true); }
    @FXML private void showBudgets() { loadView("/fxml/Budgets.fxml", "Budgets", navBudgets, true); }
    @FXML private void showGoals() { loadView("/fxml/Goals.fxml", "Goals", navGoals, true); }
    @FXML private void showReports() { loadView("/fxml/Reports.fxml", "Reports", navReports, true); }
    @FXML private void showSettings() { loadView("/fxml/Settings.fxml", "Settings", navSettings, false); }
    @FXML private void showAdmin() { loadView("/fxml/Admin.fxml", "Admin Panel", navAdmin, false); }

    private void loadView(String fxml, String title, Button activeBtn, boolean showAdd) {
        try {
            Parent view = FXMLLoader.load(getClass().getResource(fxml));
            contentPane.getChildren().setAll(view);
            pageTitleLabel.setText(title);
            addExpenseBtn.setManaged(showAdd);
            addExpenseBtn.setVisible(showAdd);
            for (Button b : navButtons) {
                b.getStyleClass().remove("nav-btn-active");
            }
            activeBtn.getStyleClass().add("nav-btn-active");
        } catch (IOException e) {
            AlertUtil.showError("Navigation Error", "Could not load " + title + ": " + e.getMessage());
        }
    }

    @FXML
    private void handleQuickAdd() {
        TransactionDialogController.showDialog(null);
    }

    @FXML
    private void handleLogout() throws IOException {
        SessionContext.getInstance().logout();
        App.showLogin();
    }
}
