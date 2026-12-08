package com.spendly.controller;

import com.spendly.dao.CategoryDao;
import com.spendly.model.Category;
import com.spendly.model.User;
import com.spendly.service.AuthService;
import com.spendly.util.AlertUtil;
import com.spendly.util.SessionContext;
import com.spendly.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class SettingsController {
    @FXML private TextField nameField, emailField, catNameField;
    @FXML private PasswordField currentPwField, newPwField, confirmPwField;
    @FXML private ComboBox<String> catTypeCombo;
    @FXML private TableView<Category> catTable;
    @FXML private TableColumn<Category, String> colCatName, colCatType, colCatSource;
    @FXML private TableColumn<Category, Void> colCatActions;

    private final AuthService authService = new AuthService();
    private final CategoryDao categoryDao = new CategoryDao();

    @FXML
    public void initialize() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u != null) {
            nameField.setText(u.getName());
            emailField.setText(u.getEmail());
        }
        catTypeCombo.setItems(FXCollections.observableArrayList("expense", "income"));
        catTypeCombo.setValue("expense");

        colCatName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colCatType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        colCatSource.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isDefault() ? "Default" : "Custom"));
        colCatActions.setCellFactory(col -> new TableCell<>() {
            private final Button del = new Button("Delete");
            {
                del.getStyleClass().add("btn-danger");
                del.setOnAction(e -> {
                    Category c = getTableView().getItems().get(getIndex());
                    if (AlertUtil.confirm("Delete Category", "Delete custom category \"" + c.getName() + "\"?")) {
                        try {
                            categoryDao.deleteUserCategory(c.getCategoryId(), SessionContext.getInstance().getCurrentUserId());
                            loadCategories();
                        } catch (Exception ex) {
                            AlertUtil.showError("Error", ex.getMessage());
                        }
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableView().getItems().get(getIndex()).isDefault()) {
                    setGraphic(null);
                } else {
                    setGraphic(del);
                }
            }
        });
        loadCategories();
    }

    @FXML
    private void updateProfile() {
        try {
            authService.updateProfile(SessionContext.getInstance().getCurrentUserId(), nameField.getText(), emailField.getText());
            AlertUtil.showInfo("Profile Updated", "Your profile has been updated.");
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    @FXML
    private void changePassword() {
        try {
            authService.changePassword(SessionContext.getInstance().getCurrentUserId(),
                    currentPwField.getText(), newPwField.getText(), confirmPwField.getText());
            currentPwField.clear();
            newPwField.clear();
            confirmPwField.clear();
            AlertUtil.showInfo("Password Changed", "Your password has been updated.");
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    @FXML
    private void addCategory() {
        try {
            int uid = SessionContext.getInstance().getCurrentUserId();
            String name = ValidationUtil.clean(catNameField.getText(), 60);
            String type = catTypeCombo.getValue();
            if (name.isEmpty()) throw new IllegalArgumentException("Category name is required.");
            if (categoryDao.existsForUser(uid, name, type)) throw new IllegalArgumentException("That category already exists.");
            categoryDao.create(uid, name, type);
            catNameField.clear();
            loadCategories();
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    private void loadCategories() {
        try {
            catTable.setItems(FXCollections.observableArrayList(
                    categoryDao.findForUser(SessionContext.getInstance().getCurrentUserId())));
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }
}
