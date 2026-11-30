package com.dssc.dao;

import com.dssc.model.Equipment;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface EquipmentDAO {

    List<Equipment> getAllEquipment() throws SQLException;

    Equipment findById(int equipmentId) throws SQLException;

    Equipment findByCode(String equipmentCode) throws SQLException;

    // Existing single-day availability method.
    int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) throws SQLException;

    // New availability method for multi-day borrowing.
    int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException;

    boolean addEquipment(Equipment equipment) throws SQLException;

    boolean updateEquipment(Equipment equipment) throws SQLException;

    boolean deleteEquipment(int equipmentId) throws SQLException;
}