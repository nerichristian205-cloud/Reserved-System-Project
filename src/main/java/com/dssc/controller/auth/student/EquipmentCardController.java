package com.dssc.controller.auth.student;

import com.dssc.model.Equipment;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.event.ActionEvent;

import java.io.File;

public class EquipmentCardController {

    @FXML private ImageView equipmentImageView;
    @FXML private Label equipmentNameLabel;
    @FXML private Label equipmentCodeLabel;
    @FXML private Label equipmentInfoLabel;
    @FXML private Label equipmentAvailableLabel;
    @FXML private Label equipmentStatusLabel;
    @FXML private Button viewDetailsButton;
    @FXML private Button addToReservationButton;

    private Equipment equipment;

    // Itong method na ito ang tatawagin natin para "ibigay" yung data sa card
    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;

        equipmentNameLabel.setText(equipment.getEquipmentName());
        equipmentCodeLabel.setText(equipment.getEquipmentCode());
        equipmentInfoLabel.setText(equipment.getDescription());

        // Ipakita ang availability (halimbawa: "Available: 2 of 5")
        equipmentAvailableLabel.setText("Available: " + equipment.getTotalQuantity()); // (Pwede natin i-adjust ang logic dito mamaya)

        // Set status text and color
        equipmentStatusLabel.setText(equipment.getStatus());
        equipmentStatusLabel.getStyleClass().add("status-" + equipment.getStatus().toLowerCase());

        // Load image from path (kung meron)
        if (equipment.getImagePath() != null && !equipment.getImagePath().isBlank()) {
            File file = new File(equipment.getImagePath());
            if (file.exists()) {
                equipmentImageView.setImage(new Image(file.toURI().toString()));
            }
        }

        // Lagyan ng ID para alam ng system kung aling equipment ang clinick
        viewDetailsButton.setUserData(equipment.getEquipmentCode());
        addToReservationButton.setUserData(equipment.getEquipmentCode());
    }

    @FXML
    private void handleViewDetails(ActionEvent event) {
        System.out.println("Viewing details for: " + equipment.getEquipmentCode());
    }

    @FXML
    private void handleAddToReservation(ActionEvent event) {
        System.out.println("Adding to reservation: " + equipment.getEquipmentCode());
    }
}