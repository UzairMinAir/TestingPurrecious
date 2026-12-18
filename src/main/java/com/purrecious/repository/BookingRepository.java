package com.purrecious.repository;

import com.purrecious.util.Db;
import com.purrecious.util.Sql;

import java.sql.Connection;
import java.util.Map;

/** SQL operations used by booking and cancellation transactions. */
public class BookingRepository {
    public Map<String, Object> service(Connection connection, long serviceId) {
        return Db.one(connection, "SELECT * FROM service WHERE serviceID = ?", serviceId);
    }

    public Map<String, Object> customerPet(Connection connection, long petId, long customerId) {
        return Db.one(connection, "SELECT * FROM pet WHERE petID = ? AND customerID = ?", petId, customerId);
    }

    public Map<String, Object> lockSchedule(Connection connection, long scheduleId) {
        return Db.one(connection, "SELECT * FROM schedule WHERE scheduleID = ? FOR UPDATE", scheduleId);
    }

    public long createPendingPayment(Connection connection, Object amount) {
        return Db.insert(connection, "INSERT INTO payment (amount, paymentStatus) VALUES (?, 'Pending')", amount);
    }

    public long createPendingBooking(Connection connection, Object appointment, Object checkIn, Object checkOut,
                                     Object total, long petId, long serviceId, long paymentId, long scheduleId) {
        return Db.insert(connection, "INSERT INTO booking (appointmentDate, checkInDate, checkOutDate, totalAmount, bookingStatus, petID, serviceID, paymentID, scheduleID) " +
                "VALUES (?,?,?,?, 'Pending', ?,?,?,?)", appointment, checkIn, checkOut, total, petId, serviceId, paymentId, scheduleId);
    }

    public void takeScheduleSlot(Connection connection, long scheduleId) {
        Db.update(connection, "UPDATE schedule SET availableSlot = availableSlot - 1 WHERE scheduleID = ?", scheduleId);
    }

    public Map<String, Object> cancellationData(Connection connection, long bookingId) {
        return Db.one(connection, "SELECT b.bookingStatus, b.scheduleID, b.paymentID, pay.paymentStatus " +
                "FROM booking b JOIN payment pay ON b.paymentID = pay.paymentID WHERE b.bookingID = ? FOR UPDATE", bookingId);
    }

    public Map<String, Object> receipt(long bookingId) {
        return Db.one(Sql.BOOKING + "WHERE b.bookingID = ?", bookingId);
    }

    public Map<String, Object> receipt(long bookingId, long customerId) {
        return Db.one(Sql.BOOKING + "WHERE b.bookingID = ? AND p.customerID = ?", bookingId, customerId);
    }

    public void markCancelled(Connection connection, long bookingId) {
        Db.update(connection, "UPDATE booking SET bookingStatus = 'Cancelled' WHERE bookingID = ?", bookingId);
    }

    public void markPaymentCancelledOrRefundPending(Connection connection, Object paymentId, Object paymentStatus) {
        Db.update(connection, "UPDATE payment SET paymentStatus = ? WHERE paymentID = ?", paymentStatus, paymentId);
    }

    public void releaseScheduleSlot(Connection connection, Object scheduleId) {
        Db.update(connection, "UPDATE schedule SET availableSlot = LEAST(totalSlot, availableSlot + 1) WHERE scheduleID = ?", scheduleId);
    }
}
