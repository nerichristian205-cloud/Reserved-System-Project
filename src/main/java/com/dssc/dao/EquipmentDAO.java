
package com.dssc.dao;

import com.dssc.model.Equipment;

import java.sql.SQLException;
import java.util.List;

public interface EquipmentDAO {

    List<Equipment> getAllEquipment() throws SQLException;

    Equipment findById(int equipmentId) throws SQLException;

    Equipment findByCode(String equipmentCode) throws SQLException;

    boolean addEquipment(Equipment equipment) throws SQLException;

    boolean updateEquipment(Equipment equipment) throws SQLException;

    boolean deleteEquipment(int equipmentId) throws SQLException;
}
