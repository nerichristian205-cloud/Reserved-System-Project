package com.dssc.model.reservation;

import com.dssc.model.Classroom;
import com.dssc.model.ReservationItem;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;









public final class ReservationRequest {

    private final Classroom classroom;

    // Event schedule (classroom schedule).
    private final LocalDate reservationDate;
    private final LocalTime startTime;
    private final LocalTime endTime;

    // Equipment borrow / return schedule.
    private final LocalDate borrowDate;
    private final LocalTime borrowTime;
    private final LocalDate returnDate;
    private final LocalTime returnTime;

    private final String purpose;
    private final List<ReservationItem> items;

    public ReservationRequest(
            Classroom classroom,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            String purpose,
            List<ReservationItem> items
    ) {
        this.classroom = classroom;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.borrowDate = borrowDate;
        this.borrowTime = borrowTime;
        this.returnDate = returnDate;
        this.returnTime = returnTime;
        this.purpose = purpose;
        this.items = items == null
                ? List.of()
                : List.copyOf(new ArrayList<>(items));
    }

    public boolean hasClassroom() {
        return classroom != null;
    }

    public boolean hasEquipment() {
        return !items.isEmpty();
    }

    



    public ReservationRequest classroomView() {
        return new ReservationRequest(
                classroom,
                reservationDate, startTime, endTime,
                null, null, null, null,
                purpose,
                List.of()
        );
    }

    




    public ReservationRequest equipmentView() {
        return new ReservationRequest(
                null,
                null, null, null,
                borrowDate, borrowTime, returnDate, returnTime,
                purpose,
                items
        );
    }

    public Classroom getClassroom() { return classroom; }

    public LocalDate getReservationDate() { return reservationDate; }

    public LocalTime getStartTime() { return startTime; }

    public LocalTime getEndTime() { return endTime; }

    public LocalDate getBorrowDate() { return borrowDate; }

    public LocalTime getBorrowTime() { return borrowTime; }

    public LocalDate getReturnDate() { return returnDate; }

    public LocalTime getReturnTime() { return returnTime; }

    public String getPurpose() { return purpose; }

    public List<ReservationItem> getItems() { return items; }
}
