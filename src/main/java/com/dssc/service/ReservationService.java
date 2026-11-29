
package com.dssc.service;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.AvailableTimeSlot;


import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.sql.SQLException;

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

    // Kinukuha ang occupied reservations sa selected classroom at date
    List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException;

    // Kinukuwenta ang available time ranges sa selected classroom at date
    List<AvailableTimeSlot> getAvailableTimeSlots(
            int classroomId,
            LocalDate reservationDate,
            LocalTime openingTime,
            LocalTime closingTime
    ) throws SQLException;

    boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    );
}
