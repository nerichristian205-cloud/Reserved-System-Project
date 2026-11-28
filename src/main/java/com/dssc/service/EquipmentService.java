package com.dssc.service;

import com.dssc.model.Equipment;

import java.util.List;

public interface EquipmentService {

    List<Equipment> getAllEquipment();

    Equipment findById(int equipmentId);

    Equipment findByCode(String equipmentCode);

    boolean addEquipment(Equipment equipment);

    boolean updateEquipment(Equipment equipment);

    boolean deleteEquipment(int equipmentId);
}