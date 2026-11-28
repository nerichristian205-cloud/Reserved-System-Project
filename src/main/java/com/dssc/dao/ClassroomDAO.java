
package com.dssc.dao;

import com.dssc.model.Classroom;
import java.sql.SQLException;
import java.util.List;

public interface ClassroomDAO {

    List<Classroom> getAllClassrooms() throws SQLException;

    Classroom findById(int classroomId) throws SQLException;

    Classroom findByCode(String classroomCode) throws SQLException;

    boolean addClassroom(Classroom classroom) throws SQLException;

    boolean updateClassroom(Classroom classroom) throws SQLException;

    boolean deleteClassroom(int classroomId) throws SQLException;
}
