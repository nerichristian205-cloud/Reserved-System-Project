
package com.dssc.service;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.ReservationItem;


import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservationService {

    List<Reservation> getAllReservations();

    List<Reservation> getReservationsByUserId(int userId);

    Reservation findById(int reservationId);

    Reservation findByCode(String reservationCode);

    boolean createReservationWithItems(
            Reservation reservation,
            List<ReservationItem> items
    );
    // Checks if the selected classroom and equipment
    // are available for the requested date and time
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    );

    boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    );
}
