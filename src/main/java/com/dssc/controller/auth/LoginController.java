package com.dssc.controller.auth;

import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.model.User;
import com.dssc.service.LoginService;
import com.dssc.service.impl.LoginServiceImpl;
import com.dssc.util.SessionManager;
import com.dssc.util.WindowDragHelper;
import com.dssc.validation.LoginValidator;
import com.dssc.Main; // Import para sa Preferences node

import java.io.IOException;
import java.util.prefs.Preferences; // Import para sa Remember Me

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField txtIdentifier;
    @FXML private PasswordField pfPassword;
    @FXML private TextField txtPasswordVisible;
    @FXML private Button btnShowPassword;
    @FXML private CheckBox cbRemember;
    @FXML private Label lblMessage;
    @FXML private Button btnLogin;
    @FXML private Hyperlink linkRegister;

    @FXML private Button btnMinimize;
    @FXML private Button btnFullscreen;
    @FXML private Button btnClose;

    private LoginService loginService;
    private Preferences prefs; // Para sa pag-save

    @FXML
    public void initialize() {
        loginService = new LoginServiceImpl(new UserDAOImpl(), new LoginValidator());
        txtPasswordVisible.setManaged(false);
        txtPasswordVisible.setVisible(false);
        lblMessage.setText("");

        // --- REMEMBER ME INITIALIZATION ---
        prefs = Preferences.userNodeForPackage(Main.class);
        String savedIdentifier = prefs.get("savedIdentifier", "");
        boolean isRemembered = prefs.getBoolean("isRemembered", false);

        if (isRemembered) {
            txtIdentifier.setText(savedIdentifier);
            cbRemember.setSelected(true);
        }
    }

    // ... (handleTogglePassword method ay mananatili dito) ...
    @FXML
    private void handleTogglePassword(ActionEvent event) {
        if (pfPassword.isVisible()) {
            txtPasswordVisible.setText(pfPassword.getText());
            pfPassword.setVisible(false);
            pfPassword.setManaged(false);
            txtPasswordVisible.setVisible(true);
            txtPasswordVisible.setManaged(true);
            btnShowPassword.setText("Hide");
        } else {
            pfPassword.setText(txtPasswordVisible.getText());
            txtPasswordVisible.setVisible(false);
            txtPasswordVisible.setManaged(false);
            pfPassword.setVisible(true);
            pfPassword.setManaged(true);
            btnShowPassword.setText("Show");
        }
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        String identifier = txtIdentifier.getText().trim();
        String password = pfPassword.isVisible() ? pfPassword.getText() : txtPasswordVisible.getText();

        String validationError = new LoginValidator().validateLogin(identifier, password);
        if (validationError != null) {
            lblMessage.setText(validationError);
            return;
        }

        User user = loginService.login(identifier, password);
        if (user == null) {
            lblMessage.setText("Invalid credentials or inactive account.");
            return;
        }

        // --- REMEMBER ME LOGIC ---
        if (cbRemember.isSelected()) {
            prefs.put("savedIdentifier", identifier);
            prefs.putBoolean("isRemembered", true);
        } else {
            prefs.remove("savedIdentifier");
            prefs.putBoolean("isRemembered", false);
        }

        SessionManager.setCurrentUser(user);

        try {
            if (user.getRoleId() == 1) {
                loadDashboard("/com.dssc/view/auth/student/StudentDashboard.fxml", event);
            } else {
                lblMessage.setText("Dashboard not available for this role.");
            }
        } catch (IOException e) {
            e.printStackTrace();
            lblMessage.setText("Unable to open dashboard.");
        }
    }

    // ... (Load Dashboard, handleRegister, Window controls methods ay mananatili dito) ...
    private void loadDashboard(String fxmlPath, ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
        Parent root = loader.load();
        Stage stage = getStage(event);
        if (stage != null) {
            Scene scene = new Scene(root);
            new WindowDragHelper().makeDraggable(scene, stage);
            stage.setScene(scene);
            stage.centerOnScreen();
        }
    }

    @FXML private void handleRegister(ActionEvent event) { /* ... */ }
    @FXML private void handleMinimize(ActionEvent event) { /* ... */ }
    @FXML private void handleFullscreen(ActionEvent event) { /* ... */ }
    @FXML private void handleClose(ActionEvent event) { /* ... */ }
    private Stage getStage(ActionEvent event) {
        if (event.getSource() instanceof Node node && node.getScene() != null) {
            return (Stage) node.getScene().getWindow();
        }
        return null;
    }
}