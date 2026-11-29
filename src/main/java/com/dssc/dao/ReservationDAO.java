
package com.dssc.dao;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;


import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;


public interface ReservationDAO {

    List<Reservation> getAllReservations() throws SQLException;

    List<Reservation> getReservationsByUserId(int userId)
            throws SQLException;

    Reservation findById(int reservationId) throws SQLException;

    Reservation findByCode(String reservationCode) throws SQLException;

    int addReservation(
            Connection connection,
            Reservation reservation
    ) throws SQLException;

    boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    ) throws SQLException;

    // Checks resource availability using an existing transaction connection

    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException;


    boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException;

    // Kinukuha ang reservations ng classroom sa napiling date
    List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException;
    
}
