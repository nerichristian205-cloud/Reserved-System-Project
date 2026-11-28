
package com.dssc.controller.auth.student;

import com.dssc.model.Classroom;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

public class ClassroomCardController {

    @FXML
    private StackPane classroomImage;

    @FXML
    private Label classroomNameLabel;

    @FXML
    private Label classroomCodeLabel;

    @FXML
    private Label classroomInfoLabel;

    @FXML
    private Label classroomStatusLabel;

    /**
     * Sets the classroom information displayed in this card.
     */
    public void setClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        classroomNameLabel.setText(
                safeText(classroom.getClassroomName())
        );

        classroomCodeLabel.setText(
                safeText(classroom.getClassroomCode())
        );

        classroomInfoLabel.setText(
                safeText(classroom.getCategoryName())
                        + " | "
                        + safeText(classroom.getBuildingName())
                        + " | Capacity: "
                        + classroom.getCapacity()
        );

        String status = safeText(classroom.getStatus());

        classroomStatusLabel.setText(status);

        classroomStatusLabel.getStyleClass().removeAll(
                "status-available",
                "status-unavailable"
        );

        if ("Active".equalsIgnoreCase(status)) {
            classroomStatusLabel.getStyleClass().add("status-available");
        } else {
            classroomStatusLabel.getStyleClass().add("status-unavailable");
        }
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }
}
