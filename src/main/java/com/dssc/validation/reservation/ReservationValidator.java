package com.dssc.validation.reservation;

import com.dssc.model.Classroom;
import com.dssc.model.ReservationItem;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.service.reservation.ReservationMode;
import com.dssc.service.reservation.ReservationModeFactory;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;








public class ReservationValidator {

    private final ReservationModeFactory modeFactory =
            new ReservationModeFactory();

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

        ReservationRequest request = new ReservationRequest(
                classroom,
                reservationDate,
                startTime,
                endTime,
                borrowDate,
                borrowTime,
                returnDate,
                returnTime,
                purpose,
                cartItems
        );

        ReservationMode mode = modeFactory.forRequest(request);

        if (mode == null) {
            return "Please select a classroom or add at least one equipment.";
        }

        return mode.validate(request);
    }
}
