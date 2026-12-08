package com.spendly.controller;

import com.spendly.model.Category;
import com.spendly.model.User;
import com.spendly.service.AdminService;
import com.spendly.util.AlertUtil;
import com.spendly.util.SessionContext;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

public class AdminController {
    @FXML private Label usersCountLabel, activeTodayLabel, txnCountLabel;
    @FXML private TextField userSearchField, defCatName;
    @FXML private ComboBox<String> defCatType;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> colUName, colUEmail, colURole, colUStatus, colULastLogin;
    @FXML private TableColumn<User, Void> colUActions;
    @FXML private TableView<Category> defCatTable;
    @FXML private TableColumn<Category, String> colDefName, colDefType;
    @FXML private TableColumn<Category, Void> colDefActions;

    private final AdminService adminService = new AdminService();

    @FXML
    public void initialize() {
        defCatType.setItems(FXCollections.observableArrayList("expense", "income"));
        defCatType.setValue("expense");

        colUName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colUEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colURole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole()));
        colUStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        colULastLogin.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getLastLogin() == null ? "—" : c.getValue().getLastLogin()));

        colUActions.setCellFactory(col -> new TableCell<>() {
            private final Button toggleBtn = new Button();
            private final Button resetBtn = new Button("Reset PW");
            private final HBox box = new HBox(6, toggleBtn, resetBtn);
            {
                toggleBtn.getStyleClass().add("btn-ghost");
                resetBtn.getStyleClass().add("btn-ghost");
                toggleBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    String next = u.isActive() ? "inactive" : "active";
                    try {
                        adminService.setUserStatus(SessionContext.getInstance().getCurrentUserId(), u.getUserId(), next);
                        loadUsers();
                    } catch (Exception ex) {
                        AlertUtil.showError("Error", ex.getMessage());
                    }
                });
                resetBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    TextInputDialog d = new TextInputDialog();
                    d.setTitle("Reset Password");
                    d.setHeaderText("Reset password for " + u.getEmail());
                    d.setContentText("New password (min 8 chars):");
                    d.showAndWait().ifPresent(pw -> {
                        try {
                            adminService.resetUserPassword(SessionContext.getInstance().getCurrentUserId(), u.getUserId(), pw);
                            AlertUtil.showInfo("Password Reset", "Password updated for " + u.getEmail());
                        } catch (Exception ex) {
                            AlertUtil.showError("Error", ex.getMessage());
                        }
                    });
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    User u = getTableView().getItems().get(getIndex());
                    toggleBtn.setText(u.isActive() ? "Deactivate" : "Activate");
                    setGraphic(box);
                }
            }
        });

        colDefName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colDefType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        colDefActions.setCellFactory(col -> new TableCell<>() {
            private final Button renameBtn = new Button("Rename");
            private final Button delBtn = new Button("Delete");
            private final HBox box = new HBox(6, renameBtn, delBtn);
            {
                renameBtn.getStyleClass().add("btn-ghost");
                delBtn.getStyleClass().add("btn-danger");
                renameBtn.setOnAction(e -> {
                    Category c = getTableView().getItems().get(getIndex());
                    TextInputDialog d = new TextInputDialog(c.getName());
                    d.setTitle("Rename Category");
                    d.setHeaderText("Rename default category");
                    d.setContentText("Name:");
                    d.showAndWait().ifPresent(name -> {
                        try {
                            adminService.renameDefaultCategory(c.getCategoryId(), name);
                            loadDefaultCategories();
                        } catch (Exception ex) {
                            AlertUtil.showError("Error", ex.getMessage());
                        }
                    });
                });
                delBtn.setOnAction(e -> {
                    Category c = getTableView().getItems().get(getIndex());
                    if (AlertUtil.confirm("Delete Default Category", "Delete \"" + c.getName() + "\"?")) {
                        try {
                            adminService.deleteDefaultCategory(c.getCategoryId());
                            loadDefaultCategories();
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

        loadStats();
        loadUsers();
        loadDefaultCategories();
    }

    private void loadStats() {
        try {
            AdminService.Stats s = adminService.getStats();
            usersCountLabel.setText(String.valueOf(s.users()));
            activeTodayLabel.setText(String.valueOf(s.activeToday()));
            txnCountLabel.setText(String.valueOf(s.transactions()));
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    @FXML
    private void loadUsers() {
        try {
            usersTable.setItems(FXCollections.observableArrayList(adminService.searchUsers(userSearchField.getText())));
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    @FXML
    private void addDefaultCategory() {
        try {
            adminService.addDefaultCategory(defCatName.getText(), defCatType.getValue());
            defCatName.clear();
            loadDefaultCategories();
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }

    private void loadDefaultCategories() {
        try {
            defCatTable.setItems(FXCollections.observableArrayList(adminService.getDefaultCategories()));
        } catch (Exception e) {
            AlertUtil.showError("Error", e.getMessage());
        }
    }
}
