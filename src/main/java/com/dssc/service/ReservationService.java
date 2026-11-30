package com.dssc.service;

import com.dssc.model.AvailableTimeSlot;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import java.sql.SQLException;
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

    // Existing method retained for compatibility.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    );

    // New method checks the complete equipment borrowing period.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    );

    List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException;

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