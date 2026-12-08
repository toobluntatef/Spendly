package com.spendly.controller;

import com.spendly.dao.CategoryDao;
import com.spendly.model.Budget;
import com.spendly.model.Category;
import com.spendly.model.Transaction;
import com.spendly.service.TransactionService;
import com.spendly.util.AlertUtil;
import com.spendly.util.CurrencyUtil;
import com.spendly.util.SessionContext;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class TransactionDialogController {
    @FXML private Label dialogTitle;
    @FXML private ComboBox<String> typeCombo;
    @FXML private TextField amountField;
    @FXML private ComboBox<Category> categoryCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> paymentCombo;
    @FXML private TextField noteField;
    @FXML private CheckBox recurringCheck;

    private final TransactionService txnService = new TransactionService();
    private final CategoryDao categoryDao = new CategoryDao();
    private List<Category> allCategories;
    private Transaction editingTxn;
    private Stage stage;

    public static void showDialog(Transaction existing) {
        try {
            FXMLLoader loader = new FXMLLoader(TransactionDialogController.class.getResource("/fxml/TransactionDialog.fxml"));
            Parent root = loader.load();
            TransactionDialogController ctrl = loader.getController();
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(existing == null ? "Add Transaction" : "Edit Transaction");
            Scene scene = new Scene(root);
            scene.getStylesheets().add(TransactionDialogController.class.getResource("/css/spendly-dark.css").toExternalForm());
            stage.setScene(scene);
            ctrl.setStage(stage);
            ctrl.setTransaction(existing);
            stage.showAndWait();
        } catch (Exception e) {
            AlertUtil.showError("Error", "Could not open transaction dialog: " + e.getMessage());
        }
    }

    @FXML
    public void initialize() {
        typeCombo.setItems(FXCollections.observableArrayList("expense", "income"));
        typeCombo.setValue("expense");
        paymentCombo.setItems(FXCollections.observableArrayList("Cash", "Card", "bKash", "Nagad", "Bank Transfer"));
        paymentCombo.setValue("Cash");
        datePicker.setValue(LocalDate.now());

        try {
            allCategories = categoryDao.findForUser(SessionContext.getInstance().getCurrentUserId());
        } catch (Exception e) {
            allCategories = List.of();
        }

        typeCombo.valueProperty().addListener((obs, oldV, newV) -> filterCategories(newV, null));
        filterCategories("expense", null);
    }

    private void setStage(Stage stage) {
        this.stage = stage;
    }

    private void setTransaction(Transaction t) {
        this.editingTxn = t;
        if (t != null) {
            dialogTitle.setText("Edit Transaction");
            typeCombo.setValue(t.getType());
            amountField.setText(t.getAmount().toPlainString());
            datePicker.setValue(LocalDate.parse(t.getTxnDate()));
            paymentCombo.setValue(t.getPaymentMethod());
            noteField.setText(t.getNote());
            recurringCheck.setSelected(t.isRecurring());
            filterCategories(t.getType(), t.getCategoryId());
        }
    }

    private void filterCategories(String type, Integer selectId) {
        List<Category> filtered = allCategories.stream().filter(c -> c.getType().equals(type)).toList();
        categoryCombo.setItems(FXCollections.observableArrayList(filtered));
        if (selectId != null) {
            filtered.stream().filter(c -> c.getCategoryId() == selectId).findFirst().ifPresent(categoryCombo::setValue);
        } else if (!filtered.isEmpty()) {
            categoryCombo.setValue(filtered.get(0));
        }
    }

    @FXML
    private void handleSave() {
        try {
            Transaction t = editingTxn == null ? new Transaction() : editingTxn;
            t.setUserId(SessionContext.getInstance().getCurrentUserId());
            t.setType(typeCombo.getValue());
            t.setAmount(new BigDecimal(amountField.getText().trim()));
            Category cat = categoryCombo.getValue();
            t.setCategoryId(cat != null ? cat.getCategoryId() : null);
            t.setTxnDate(datePicker.getValue() != null ? datePicker.getValue().toString() : "");
            t.setPaymentMethod(paymentCombo.getValue());
            t.setNote(noteField.getText());
            t.setRecurring(recurringCheck.isSelected());

            Optional<Budget> warning = txnService.saveTransaction(t);
            stage.close();

            warning.ifPresent(b -> {
                if (b.getPercent() >= 100) {
                    AlertUtil.showError("Budget Exceeded",
                            "Budget exceeded for " + b.getCategoryName() + ": " +
                                    CurrencyUtil.format(b.getSpentAmount()) + " of " +
                                    CurrencyUtil.format(b.getLimitAmount()) + " (" + b.getPercent() + "%)");
                } else {
                    AlertUtil.showWarning("Budget Warning",
                            "Careful – you have used " + b.getPercent() + "% of your " + b.getCategoryName() + " budget.");
                }
            });
        } catch (NumberFormatException e) {
            AlertUtil.showError("Invalid Amount", "Please enter a valid numeric amount.");
        } catch (Exception e) {
            AlertUtil.showError("Validation Error", e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        stage.close();
    }
}
