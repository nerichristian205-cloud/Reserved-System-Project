package com.dssc.service;

import com.dssc.model.Equipment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface EquipmentService {

    List<Equipment> getAllEquipment();

    Equipment findById(int equipmentId);

    Equipment findByCode(String equipmentCode);

    int getAvailableQuantity(int equipmentId, LocalDate reservationDate, LocalTime startTime, LocalTime endTime );

    boolean addEquipment(Equipment equipment);

    boolean updateEquipment(Equipment equipment);

    boolean deleteEquipment(int equipmentId);
}