package com.purrecious.service;

import com.purrecious.repository.BookingRepository;
import com.purrecious.util.Db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/** Booking rules, payment completion, and booking transaction boundaries. */
public class BookingService {
    private final BookingRepository repository;

    public BookingService() {
        this(new BookingRepository());
    }

    public BookingService(BookingRepository repository) {
        this.repository = repository;
    }

    public static class BookingException extends Exception {
        public BookingException(String message) { super(message); }
    }

    public long create(long customerId, long serviceId, long petId, long scheduleId, String checkOut) throws BookingException {
        try (Connection connection = Db.get()) {
            connection.setAutoCommit(false);
            try {
                Map<String, Object> service = repository.service(connection, serviceId);
                Map<String, Object> pet = repository.customerPet(connection, petId, customerId);
                if (service == null || pet == null)
                    throw new BookingException("Please choose a service and one of your cats.");

                Map<String, Object> schedule = repository.lockSchedule(connection, scheduleId);
                LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));
                if (schedule == null || ((java.sql.Date) schedule.get("scheduleDate")).toLocalDate().isBefore(today))
                    throw new BookingException("Please choose a valid schedule.");
                if (((Number) schedule.get("availableSlot")).intValue() < 1)
                    throw new BookingException("Sorry, that schedule just became full. Please pick another.");
                if (service.get("outletID") != null &&
                        ((Number) service.get("outletID")).longValue() != ((Number) schedule.get("outletID")).longValue())
                    throw new BookingException("That service is not offered at the chosen branch.");

                LocalDate checkIn = ((java.sql.Date) schedule.get("scheduleDate")).toLocalDate();
                BigDecimal total = (BigDecimal) service.get("price");
                java.sql.Date checkOutDate = null;
                if ("Boarding".equals(service.get("serviceType"))) {
                    LocalDate out;
                    try {
                        out = LocalDate.parse(checkOut);
                    } catch (Exception e) {
                        throw new BookingException("Check-out date must be after the check-in date.");
                    }
                    long nights = ChronoUnit.DAYS.between(checkIn, out);
                    if (nights < 1)
                        throw new BookingException("Check-out date must be after the check-in date.");
                    total = total.multiply(BigDecimal.valueOf(nights));
                    checkOutDate = java.sql.Date.valueOf(out);
                }

                long paymentId = repository.createPendingPayment(connection, total);
                Timestamp appointment = Timestamp.valueOf(LocalDateTime.of(checkIn,
                        ((java.sql.Time) schedule.get("startTime")).toLocalTime()));
                long bookingId = repository.createPendingBooking(connection, appointment, java.sql.Date.valueOf(checkIn),
                        checkOutDate, total, petId, serviceId, paymentId, scheduleId);
                repository.takeScheduleSlot(connection, scheduleId);
                connection.commit();
                return bookingId;
            } catch (BookingException e) {
                connection.rollback();
                throw e;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (java.sql.SQLException e) {
            throw new Db.DbException(e);
        }
    }

    public boolean cancel(long bookingId) {
        try (Connection connection = Db.get()) {
            connection.setAutoCommit(false);
            try {
                Map<String, Object> booking = repository.cancellationData(connection, bookingId);
                if (booking == null || "Cancelled".equals(booking.get("bookingStatus")) ||
                        "Completed".equals(booking.get("bookingStatus"))) {
                    connection.rollback();
                    return false;
                }
                repository.markCancelled(connection, bookingId);
                Object paymentStatus = "Paid".equals(booking.get("paymentStatus")) ? "Refund Pending" : "Cancelled";
                repository.markPaymentCancelledOrRefundPending(connection, booking.get("paymentID"), paymentStatus);
                repository.releaseScheduleSlot(connection, booking.get("scheduleID"));
                connection.commit();
                return true;
            } catch (RuntimeException e) {
                connection.rollback();
                return false;
            }
        } catch (java.sql.SQLException e) {
            throw new Db.DbException(e);
        }
    }
}
