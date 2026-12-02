package com.dssc.model.reservation;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import java.util.ArrayList;
import java.util.List;














public class ReservationBooking {

    public enum Kind {
        CLASSROOM,
        EQUIPMENT
    }

    private final Kind kind;
    private final Reservation reservation;
    private final List<ReservationItem> items;

    public ReservationBooking(
            Kind kind,
            Reservation reservation,
            List<ReservationItem> items
    ) {
        this.kind = kind;
        this.reservation = reservation;
        this.items = items == null
                ? new ArrayList<>()
                : new ArrayList<>(items);
    }

    public Kind getKind() {
        return kind;
    }

    public boolean isClassroomBooking() {
        return kind == Kind.CLASSROOM;
    }

    public boolean isEquipmentBooking() {
        return kind == Kind.EQUIPMENT;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public List<ReservationItem> getItems() {
        return items;
    }
}
