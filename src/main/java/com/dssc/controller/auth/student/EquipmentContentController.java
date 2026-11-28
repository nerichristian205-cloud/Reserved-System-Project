package com.dssc.controller.auth.student;

import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.model.Equipment;
import com.dssc.service.EquipmentService;
import com.dssc.service.impl.EquipmentServiceImpl;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class EquipmentContentController {

    // OOP Abstraction: Service layer ang tawag natin
    private final EquipmentService equipmentService = new EquipmentServiceImpl(new EquipmentDAOImpl());

    private List<Equipment> equipmentList = new ArrayList<>();

    @FXML private TextField equipmentSearchField;
    @FXML private ComboBox<String> equipmentCategoryComboBox;
    @FXML private ComboBox<String> equipmentAvailabilityComboBox;
    @FXML private ComboBox<String> equipmentSortComboBox;
    @FXML private FlowPane equipmentCardsPane;

    @FXML
    public void initialize() {
        initializeFilters();
        loadEquipmentData();
    }

    private void initializeFilters() {
        equipmentCategoryComboBox.getItems().setAll("All Categories");
        equipmentCategoryComboBox.setValue("All Categories");

        equipmentAvailabilityComboBox.getItems().setAll("All Status", "Available", "Unavailable");
        equipmentAvailabilityComboBox.setValue("All Status");

        equipmentSortComboBox.getItems().setAll("Name (A-Z)", "Name (Z-A)", "Quantity (Low-High)", "Quantity (High-Low)");
        equipmentSortComboBox.setValue("Name (A-Z)");
    }

    private void loadEquipmentData() {
        // OOP Abstraction: Database query logic is hidden inside Service/DAO
        equipmentList = equipmentService.getAllEquipment();
        renderCards(equipmentList);
    }

    private void renderCards(List<Equipment> items) {
        equipmentCardsPane.getChildren().clear();

        for (Equipment equipment : items) {
            try {
                // Load reusable card FXML
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/com.dssc/view/auth/student/student-content/components/EquipmentCard.fxml")
                );

                VBox card = loader.load();

                // Get its controller para ma-set ang data
                EquipmentCardController cardController = loader.getController();
                cardController.setEquipment(equipment);

                equipmentCardsPane.getChildren().add(card);

            } catch (IOException e) {
                System.err.println("Failed to load equipment card: " + equipment.getEquipmentName());
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleEquipmentSearch() {
        // Pwede natin itong lagyan ng filter logic later
        System.out.println("Searching: " + equipmentSearchField.getText());
    }

    @FXML
    private void handleEquipmentFilterChanged() {
        System.out.println("Filter changed.");
    }
}