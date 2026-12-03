package com.purrecious.util;

import java.sql.Connection;
import java.util.Map;

/** Shared SQL + booking rules. */
public final class Sql {
    private Sql() {}

    /** Joined booking view. Append your own WHERE / ORDER BY. */
    public static final String BOOKING =
        "SELECT b.*, p.petName, p.breed, p.customerID, c.customerName, c.customerEmail, " +
        "s.serviceName, s.serviceType, s.price, sc.scheduleDate, sc.startTime, sc.endTime, " +
        "o.outletID, o.outletName, o.outletPhone, pay.paymentStatus, pay.paymentMethod, pay.paymentDate " +
        "FROM booking b JOIN pet p ON b.petID = p.petID JOIN customer c ON p.customerID = c.customerID " +
        "JOIN service s ON b.serviceID = s.serviceID JOIN schedule sc ON b.scheduleID = sc.scheduleID " +
        "JOIN outlet o ON sc.outletID = o.outletID JOIN payment pay ON b.paymentID = pay.paymentID ";

    /** Cancel a booking: frees the slot and flags the payment. Returns false if it cannot be cancelled. */
    public static boolean cancelBooking(long bookingID) {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                Map<String, Object> b = Db.one(c, "SELECT b.bookingStatus, b.scheduleID, b.paymentID, pay.paymentStatus " +
                    "FROM booking b JOIN payment pay ON b.paymentID = pay.paymentID WHERE b.bookingID = ? FOR UPDATE", bookingID);
                if (b == null || "Cancelled".equals(b.get("bookingStatus")) || "Completed".equals(b.get("bookingStatus"))) { c.rollback(); return false; }
                Db.update(c, "UPDATE booking SET bookingStatus = 'Cancelled' WHERE bookingID = ?", bookingID);
                Db.update(c, "UPDATE payment SET paymentStatus = ? WHERE paymentID = ?", "Paid".equals(b.get("paymentStatus")) ? "Refund Pending" : "Cancelled", b.get("paymentID"));
                Db.update(c, "UPDATE schedule SET availableSlot = LEAST(totalSlot, availableSlot + 1) WHERE scheduleID = ?", b.get("scheduleID"));
                c.commit();
                return true;
            } catch (RuntimeException ex) { c.rollback(); return false; }
        } catch (java.sql.SQLException e) { throw new Db.DbException(e); }
    }
}
