
package com.dssc.validation.reservation;

import com.dssc.model.Classroom;
import com.dssc.model.ReservationItem;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class ReservationValidator {

    private final ClassroomOnlyValidator classroomOnlyValidator =
            new ClassroomOnlyValidator();

    private final EquipmentOnlyValidator equipmentOnlyValidator =
            new EquipmentOnlyValidator();

    private final ClassroomEquipmentValidator classroomEquipmentValidator =
            new ClassroomEquipmentValidator();

    private final EquipmentCartValidator equipmentCartValidator =
            new EquipmentCartValidator();

    public String validate(
            Classroom classroom,
            List<ReservationItem> cartItems,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            String purpose
    ) {

        boolean hasClassroom = classroom != null;
        boolean hasEquipment = cartItems != null
                && !cartItems.isEmpty();

        // 1. Resource selection
        if (!hasClassroom && !hasEquipment) {
            return "Please select a classroom or add at least one equipment.";
        }

        // 2. Purpose
        String purposeError = validatePurpose(purpose);

        if (purposeError != null) {
            return purposeError;
        }

        // 3. Classroom Only
        if (hasClassroom && !hasEquipment) {
            return classroomOnlyValidator.validate(
                    reservationDate,
                    startTime,
                    endTime
            );
        }

        // 4. Equipment Cart
        String cartError = equipmentCartValidator.validate(cartItems);

        if (cartError != null) {
            return cartError;
        }

        // 5. Equipment Only
        if (!hasClassroom && hasEquipment) {
            return equipmentOnlyValidator.validate(
                    borrowDate,
                    borrowTime,
                    returnDate,
                    returnTime
            );
        }

        // 6. Classroom + Equipment
        return classroomEquipmentValidator.validate(
                reservationDate,
                startTime,
                endTime,
                borrowDate,
                borrowTime,
                returnDate,
                returnTime
        );
    }

    private String validatePurpose(String purpose) {

        String value = purpose != null
                ? purpose.trim()
                : "";

        if (value.isEmpty()) {
            return "Please provide the purpose of your reservation.";
        }

        if (value.length() > 120) {
            return "Purpose must not exceed 120 characters.";
        }

        return null;
    }
}
