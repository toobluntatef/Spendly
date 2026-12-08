package com.spendly.controller;

import com.spendly.App;
import com.spendly.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

public class RegisterController {
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private Label errorLabel;

    private final AuthService authService = new AuthService();

    @FXML
    private void handleRegister() {
        try {
            authService.register(nameField.getText(), emailField.getText(), passwordField.getText(), confirmField.getText());
            App.showMain();
        } catch (Exception e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setManaged(true);
            errorLabel.setVisible(true);
        }
    }

    @FXML
    private void goToLogin() throws IOException {
        App.showLogin();
    }
}
