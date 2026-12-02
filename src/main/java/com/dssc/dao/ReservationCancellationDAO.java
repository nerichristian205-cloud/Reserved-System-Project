package com.dssc.dao;

import java.sql.SQLException;




public interface ReservationCancellationDAO {

    





    boolean cancelPendingReservation(
            int reservationId,
            int userId
    ) throws SQLException;
}
