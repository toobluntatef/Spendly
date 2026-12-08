package com.spendly.controller;

import com.spendly.dao.CategoryDao;
import com.spendly.model.Category;
import com.spendly.model.Transaction;
import com.spendly.service.TransactionService;
import com.spendly.util.AlertUtil;
import com.spendly.util.CurrencyUtil;
import com.spendly.util.SessionContext;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.util.List;

public class TransactionsController {
    @FXML private TextField searchField, minAmount, maxAmount;
    @FXML private ComboBox<String> typeFilter, sortByCombo, sortDirCombo;
    @FXML private ComboBox<Category> categoryFilter;
    @FXML private DatePicker fromDate, toDate;
    @FXML private TableView<Transaction> txnTable;
    @FXML private TableColumn<Transaction, String> colDate, colType, colCategory, colAmount, colPayment, colNote;
    @FXML private TableColumn<Transaction, Void> colActions;
    @FXML private Label pageInfoLabel;
    @FXML private Button prevBtn, nextBtn;

    private final TransactionService txnService = new TransactionService();
    private final CategoryDao categoryDao = new CategoryDao();
    private int currentPage = 1;
    private int totalPages = 1;
    private static final int PER_PAGE = 10;

    @FXML
    public void initialize() {
        typeFilter.setItems(FXCollections.observableArrayList("All Types", "expense", "income"));
        typeFilter.setValue("All Types");
        sortByCombo.setItems(FXCollections.observableArrayList("date", "amount", "category"));
        sortByCombo.setValue("date");
        sortDirCombo.setItems(FXCollections.observableArrayList("DESC", "ASC"));
        sortDirCombo.setValue("DESC");

        try {
            List<Category> cats = categoryDao.findForUser(SessionContext.getInstance().getCurrentUserId());
            Category all = new Category(0, null, "All Categories", "expense");
            categoryFilter.getItems().add(all);
            categoryFilter.getItems().addAll(cats);
            categoryFilter.setValue(all);
        } catch (Exception ignored) {}

        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTxnDate()));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCategoryName() == null ? "Uncategorised" : c.getValue().getCategoryName()));
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(CurrencyUtil.format(c.getValue().getAmount())));
        colPayment.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentMethod()));
        colNote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNote()));

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button delBtn = new Button("Delete");
            private final HBox box = new HBox(6, editBtn, delBtn);
            {
                editBtn.getStyleClass().add("btn-ghost");
                delBtn.getStyleClass().add("btn-danger");
                editBtn.setOnAction(e -> {
                    Transaction t = getTableView().getItems().get(getIndex());
                    TransactionDialogController.showDialog(t);
                });
                delBtn.setOnAction(e -> {
                    Transaction t = getTableView().getItems().get(getIndex());
                    if (AlertUtil.confirm("Delete Transaction", "Are you sure you want to delete this transaction?")) {
                        try {
                            txnService.deleteTransaction(SessionContext.getInstance().getCurrentUserId(), t.getTxnId());
                        } catch (Exception ex) {
                            AlertUtil.showError("Error", ex.getMessage());
                        }
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        SessionContext.getInstance().addDataChangeListener(this::loadData);
        loadData();
    }

    @FXML
    private void applyFilters() {
        currentPage = 1;
        loadData();
    }

    @FXML
    private void resetFilters() {
        searchField.clear();
        typeFilter.setValue("All Types");
        if (!categoryFilter.getItems().isEmpty()) categoryFilter.setValue(categoryFilter.getItems().get(0));
        fromDate.setValue(null);
        toDate.setValue(null);
        minAmount.clear();
        maxAmount.clear();
        sortByCombo.setValue("date");
        sortDirCombo.setValue("DESC");
        currentPage = 1;
        loadData();
    }

    @FXML
    private void prevPage() {
        if (currentPage > 1) {
            currentPage--;
            loadData();
        }
    }

    @FXML
    private void nextPage() {
        if (currentPage < totalPages) {
            currentPage++;
            loadData();
        }
    }

    private void loadData() {
        try {
            int uid = SessionContext.getInstance().getCurrentUserId();
            String kw = searchField.getText();
            String type = "All Types".equals(typeFilter.getValue()) ? null : typeFilter.getValue();
            Category cat = categoryFilter.getValue();
            Integer catId = (cat != null && cat.getCategoryId() > 0) ? cat.getCategoryId() : null;
            String from = fromDate.getValue() != null ? fromDate.getValue().toString() : null;
            String to = toDate.getValue() != null ? toDate.getValue().toString() : null;
            BigDecimal min = parseOpt(minAmount.getText());
            BigDecimal max = parseOpt(maxAmount.getText());

            int total = txnService.countSearch(uid, kw, catId, type, from, to, min, max);
            totalPages = Math.max(1, (int) Math.ceil((double) total / PER_PAGE));
            if (currentPage > totalPages) currentPage = totalPages;

            List<Transaction> list = txnService.search(uid, kw, catId, type, from, to, min, max,
                    sortByCombo.getValue(), sortDirCombo.getValue(), currentPage, PER_PAGE);
            txnTable.setItems(FXCollections.observableArrayList(list));
            pageInfoLabel.setText("Page " + currentPage + " of " + totalPages + " (" + total + " items)");
            prevBtn.setDisable(currentPage <= 1);
            nextBtn.setDisable(currentPage >= totalPages);
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    private BigDecimal parseOpt(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        return new BigDecimal(s.trim());
    }
}
