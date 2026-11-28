package com.dssc.controller.auth.student;

import com.dssc.model.User;
import com.dssc.util.SessionManager;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class StudentDashboardController {

    @FXML private BorderPane rootPane;
    @FXML private Button dashboardButton;
    @FXML private Button classroomsButton;
    @FXML private Button equipmentButton;
    @FXML private Button makeReservationButton;
    @FXML private Button myReservationsButton;
    @FXML private Button logoutButton;

    @FXML private Label pageTitleLabel;
    @FXML private Label userInitialLabel;
    @FXML private Label userInfoLabel;
    @FXML private Label roleLabel;
    @FXML private StackPane contentArea;

    // Window controls
    @FXML private Button btnMinimize;
    @FXML private Button btnFullscreen;
    @FXML private Button btnClose;

    private Button activeButton;

    @FXML
    public void initialize() {
        loadUserInformation();
        loadDashboardContent();
        setActiveButton(dashboardButton);
    }

    private void loadUserInformation() {
        User currentUser = SessionManager.getCurrentUser();

        if (currentUser == null) {
            System.err.println("No active user session found.");
            return;
        }

        String fullName = currentUser.getFullName();
        if (fullName == null || fullName.trim().isEmpty()) {
            fullName = "User";
        }

        userInfoLabel.setText(fullName);
        userInitialLabel.setText(fullName.substring(0, 1).toUpperCase());

        String role;
        switch (currentUser.getRoleId()) {
            case 1:
                role = "Student";
                break;
            case 2:
                role = "Faculty";
                break;
            case 3:
                role = "Admin";
                break;
            default:
                role = "Unknown Role";
                break;
        }

        roleLabel.setText(role);
    }

    @FXML
    private void handleDashboardNav() {
        loadContent(
                "/com.dssc/view/auth/student/student-content/DashboardContent.fxml",
                "Dashboard",
                dashboardButton
        );
    }

    @FXML
    private void handleClassroomNav() {
        loadContent(
                "/com.dssc/view/auth/student/student-content/ClassroomContent.fxml",
                "Classrooms",
                classroomsButton
        );
    }

    @FXML
    private void handleEquipmentNav() {
        loadContent(
                "/com.dssc/view/auth/student/student-content/EquipmentContent.fxml",
                "Equipment",
                equipmentButton
        );
    }

    @FXML
    private void handleMakeReservationNav() {
        loadContent(
                "/com.dssc/view/auth/student/student-content/MakeReservationContent.fxml",
                "Make Reservation",
                makeReservationButton
        );
    }

    @FXML
    private void handleMyReservationsNav() {
        loadContent(
                "/com.dssc/view/auth/student/student-content/MyReservationsContent.fxml",
                "My Reservations",
                myReservationsButton
        );
    }

    private void loadDashboardContent() {
        loadContent(
                "/com.dssc/view/auth/student/student-content/DashboardContent.fxml",
                "Dashboard",
                dashboardButton
        );
    }

    private void loadContent(
            String fxmlPath,
            String pageTitle,
            Button selectedButton) {

        try {
            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {
                System.err.println("FXML file not found: " + fxmlPath);
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Parent content = loader.load();

            contentArea.getChildren().setAll(content);

            pageTitleLabel.setText(pageTitle);
            setActiveButton(selectedButton);

        } catch (IOException e) {
            System.err.println("Failed to load content: " + fxmlPath);
            e.printStackTrace();
        }
    }

    private void setActiveButton(Button selectedButton) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("nav-button-active");
        }

        activeButton = selectedButton;

        if (activeButton != null && !activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }

    @FXML
    private void handleLogout() {
        SessionManager.clearSession();

        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(
                            getClass().getResource(
                                    "/com.dssc/view/auth/Login.fxml"
                            )
                    )
            );

            Parent loginRoot = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.getScene().setRoot(loginRoot);

        } catch (IOException | NullPointerException e) {
            System.err.println("Failed to return to Login screen.");
            e.printStackTrace();
        }
    }

    // Window controls
    @FXML
    private void handleMinimize(ActionEvent event) {
        Stage stage = (Stage) rootPane.getScene().getWindow();
        if (stage != null) {
            stage.setIconified(true);
        }
    }

    @FXML
    private void handleFullscreen(ActionEvent event) {
        Stage stage = (Stage) rootPane.getScene().getWindow();
        if (stage != null) {
            stage.setFullScreen(!stage.isFullScreen());
        }
    }

    @FXML
    private void handleClose(ActionEvent event) {
        Stage stage = (Stage) rootPane.getScene().getWindow();
        if (stage != null) {
            stage.close();
        }
    }
}