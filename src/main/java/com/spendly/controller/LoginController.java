package com.spendly.controller;

import com.spendly.App;
import com.spendly.service.AuthService;
import com.spendly.util.AlertUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

public class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private final AuthService authService = new AuthService();

    @FXML
    private void handleLogin() {
        try {
            authService.login(emailField.getText(), passwordField.getText());
            App.showMain();
        } catch (Exception e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setManaged(true);
            errorLabel.setVisible(true);
        }
    }

    @FXML
    private void goToRegister() throws IOException {
        App.showRegister();
    }

    @FXML
    private void handleForgot() {
        AlertUtil.showInfo("Forgot Password",
                "Spendly does not send password-reset emails.\nPlease contact your administrator to reset your password from the Admin Panel.");
    }
}
