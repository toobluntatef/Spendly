package com.spendly;

import com.spendly.db.DatabaseManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        DatabaseManager.getInstance();
        primaryStage = stage;
        primaryStage.setTitle("Spendly – Expense Tracker");
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(680);
        showLogin();
        primaryStage.show();
    }

    public static void showLogin() throws IOException {
        setScene("/fxml/Login.fxml", 480, 560);
    }

    public static void showRegister() throws IOException {
        setScene("/fxml/Register.fxml", 480, 620);
    }

    public static void showMain() throws IOException {
        setScene("/fxml/MainLayout.fxml", 1220, 780);
    }

    private static void setScene(String fxml, double w, double h) throws IOException {
        Parent root = FXMLLoader.load(App.class.getResource(fxml));
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(App.class.getResource("/css/spendly-dark.css").toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
