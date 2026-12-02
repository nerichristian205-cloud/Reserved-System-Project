package com.dssc.service;




public interface ReservationCancellationService {

    enum CancellationResult {
        CANCELLED,
        NOT_ELIGIBLE,
        ERROR
    }

    CancellationResult cancelPendingReservation(
            int reservationId,
            int userId
    );
}
