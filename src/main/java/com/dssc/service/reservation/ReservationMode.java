package com.dssc.service.reservation;

import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;

import java.util.List;









public interface ReservationMode {

    String getName();

    
    String validate(ReservationRequest request);

    



    List<ReservationBooking> buildBookings(ReservationRequest request);

    String getAvailableMessage();
}
