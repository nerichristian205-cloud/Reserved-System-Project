package com.dssc.service.reservation;

import com.dssc.model.Reservation;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.validation.reservation.PurposeValidator;

/**
 * Shared behavior for reservation modes.
 *
 * Keeps common purpose validation and reservation defaults in one place
 * without changing the reservation workflow or database structure.
 */
public abstract class AbstractReservationMode implements ReservationMode {

    private final PurposeValidator purposeValidator =
            new PurposeValidator();

    protected final String validatePurpose(String purpose) {
        return purposeValidator.validate(purpose);
    }

    protected final void applyCommonReservationFields(
            Reservation reservation,
            ReservationRequest request
    ) {
        String purpose = request.getPurpose();

        reservation.setPurpose(
                purpose == null ? "" : purpose.trim()
        );
        reservation.setStatus("Pending");
    }
}
