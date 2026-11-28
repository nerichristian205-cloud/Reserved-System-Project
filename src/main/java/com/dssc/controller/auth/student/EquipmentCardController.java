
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

    @FXML
    private ImageView equipmentImageView;

    @FXML
    private Label equipmentNameLabel;

    @FXML
    private Label equipmentCodeLabel;

    @FXML
    private Label equipmentInfoLabel;

    @FXML
    private Label equipmentAvailableLabel;

    @FXML
    private Label equipmentStatusLabel;

    @FXML
    private Button viewDetailsButton;

    @FXML
    private Button addToReservationButton;

    private Equipment equipment;

    // ==========================================================
    // SET EQUIPMENT DATA
    // ==========================================================

    public void setEquipment(Equipment equipment) {

        this.equipment = equipment;

        if (equipment == null) {
            return;
        }

        // Equipment name
        equipmentNameLabel.setText(
                equipment.getEquipmentName() != null
                        ? equipment.getEquipmentName()
                        : "Unnamed Equipment"
        );

        // Equipment code
        equipmentCodeLabel.setText(
                equipment.getEquipmentCode() != null
                        ? equipment.getEquipmentCode()
                        : "N/A"
        );

        // Equipment description
        equipmentInfoLabel.setText(
                equipment.getDescription() != null
                        && !equipment.getDescription().isBlank()
                        ? equipment.getDescription()
                        : "No description available."
        );

        // ======================================================
        // AVAILABILITY
        // ======================================================

        equipmentAvailableLabel.setText(
                "Available: " + equipment.getTotalQuantity()
        );

        // ======================================================
        // STATUS TEXT AND BADGE COLOR
        // ======================================================

        String equipmentStatus = equipment.getStatus();

        if (equipmentStatus == null || equipmentStatus.isBlank()) {
            equipmentStatus = "Unavailable";
        }

        equipmentStatusLabel.setText(equipmentStatus);

        // Remove previous status classes to prevent duplication
        equipmentStatusLabel.getStyleClass().removeAll(
                "badge-available",
                "badge-lowstock",
                "badge-unavailable",
                "status-available",
                "status-lowstock",
                "status-unavailable"
        );

        // Normalize status text
        String normalizedStatus = equipmentStatus
                .trim()
                .toLowerCase();

        // Apply correct badge class
        switch (normalizedStatus) {

            case "available" ->
                    equipmentStatusLabel.getStyleClass()
                            .add("badge-available");

            case "unavailable" ->
                    equipmentStatusLabel.getStyleClass()
                            .add("badge-unavailable");

            case "low stock", "lowstock" ->
                    equipmentStatusLabel.getStyleClass()
                            .add("badge-lowstock");

            default ->
                    equipmentStatusLabel.getStyleClass()
                            .add("badge-lowstock");
        }

        // ======================================================
        // EQUIPMENT IMAGE
        // ======================================================

        equipmentImageView.setImage(null);

        String imagePath = equipment.getImagePath();

        if (imagePath != null && !imagePath.isBlank()) {

            File imageFile = new File(imagePath);

            if (imageFile.exists() && imageFile.isFile()) {

                try {

                    Image image = new Image(
                            imageFile.toURI().toString(),
                            true
                    );

                    equipmentImageView.setImage(image);

                } catch (Exception e) {

                    System.err.println(
                            "Failed to load equipment image: "
                                    + imagePath
                    );

                    e.printStackTrace();
                }
            }
        }

        // ======================================================
        // BUTTON USER DATA
        // ======================================================

        String equipmentCode = equipment.getEquipmentCode();

        viewDetailsButton.setUserData(equipmentCode);
        addToReservationButton.setUserData(equipmentCode);
    }

    // ==========================================================
    // VIEW DETAILS BUTTON
    // ==========================================================

    @FXML
    private void handleViewDetails(ActionEvent event) {

        if (equipment == null) {
            return;
        }

        System.out.println(
                "Viewing details for: "
                        + equipment.getEquipmentCode()
        );
    }

    // ==========================================================
    // ADD TO RESERVATION BUTTON
    // ==========================================================

    @FXML
    private void handleAddToReservation(ActionEvent event) {

        if (equipment == null) {
            return;
        }

        System.out.println(
                "Adding to reservation: "
                        + equipment.getEquipmentCode()
        );
    }
}
