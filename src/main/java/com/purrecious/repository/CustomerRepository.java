package com.purrecious.repository;

import com.purrecious.util.Db;
import com.purrecious.util.Sql;

import java.util.HashMap;
import java.util.Map;

/** JDBC queries and writes for customer-owned data and screens. */
public class CustomerRepository {
    public Map<String, Object> dashboard(long customerId) {
        Map<String, Object> result = new HashMap<>();
        result.put("pets", Db.count("SELECT COUNT(*) FROM pet WHERE customerID = ?", customerId));
        result.put("nActive", Db.count("SELECT COUNT(*) FROM booking b JOIN pet p ON b.petID = p.petID WHERE p.customerID = ? AND b.bookingStatus IN ('Pending','Confirmed')", customerId));
        result.put("groom", Db.count("SELECT COUNT(*) FROM booking b JOIN pet p ON b.petID = p.petID JOIN service s ON b.serviceID = s.serviceID " +
                "WHERE p.customerID = ? AND s.serviceType = 'Grooming' AND b.bookingStatus = 'Completed'", customerId));
        result.put("spent", Db.sum("SELECT COALESCE(SUM(pay.amount),0) FROM booking b JOIN pet p ON b.petID = p.petID JOIN payment pay ON b.paymentID = pay.paymentID " +
                "WHERE p.customerID = ? AND pay.paymentStatus = 'Paid'", customerId));
        result.put("next", Db.one(Sql.BOOKING + "WHERE p.customerID = ? AND b.bookingStatus IN ('Pending','Confirmed') AND b.checkInDate >= CURRENT_DATE " +
                "ORDER BY b.checkInDate, sc.startTime LIMIT 1", customerId));
        return result;
    }

    public java.util.List<Map<String, Object>> pets(long customerId) {
        return Db.all("SELECT * FROM pet WHERE customerID = ? ORDER BY petID", customerId);
    }

    public Map<String, Object> pet(long petId, long customerId) {
        return Db.one("SELECT * FROM pet WHERE petID = ? AND customerID = ?", petId, customerId);
    }

    public boolean ownsPet(long petId, long customerId) {
        return pet(petId, customerId) != null;
    }

    public void updatePet(long petId, long customerId, String name, String breed, int age, double weight,
                          String vaccination, String notes) {
        Db.update("UPDATE pet SET petName=?, breed=?, age=?, weight=?, vaccinationStatus=?, notes=? WHERE petID=? AND customerID=?",
                name, breed, age, weight, vaccination, notes, petId, customerId);
    }

    public void createPet(long customerId, String name, String breed, int age, double weight,
                          String vaccination, String notes) {
        Db.insert("INSERT INTO pet (petName, breed, age, weight, vaccinationStatus, notes, customerID) VALUES (?,?,?,?,?,?,?)",
                name, breed, age, weight, vaccination, notes, customerId);
    }

    public java.util.List<Map<String, Object>> services() {
        return Db.all("SELECT * FROM service ORDER BY serviceType, price");
    }

    public java.util.List<Map<String, Object>> outlets() {
        return Db.all("SELECT * FROM outlet");
    }

    public java.util.List<Map<String, Object>> upcomingSchedules() {
        return Db.all("SELECT sc.*, o.outletName FROM schedule sc JOIN outlet o ON sc.outletID = o.outletID " +
                "WHERE sc.scheduleDate >= CURRENT_DATE ORDER BY sc.scheduleDate, sc.startTime");
    }

    public Map<String, Object> account(long customerId) {
        return Db.one("SELECT * FROM customer WHERE customerID = ?", customerId);
    }

    public boolean emailInUse(String email, long customerId) {
        return Db.count("SELECT (SELECT COUNT(*) FROM customer WHERE customerEmail = ? AND customerID <> ?) + " +
                "(SELECT COUNT(*) FROM staff WHERE staffEmail = ?)", email, customerId, email) > 0;
    }

    public void updateAccount(long customerId, String name, String email, String phone, String address, String passwordHash) {
        Db.update("UPDATE customer SET customerName=?, customerEmail=?, customerPhone=?, customerAddress=? WHERE customerID=?",
                name, email, phone, address, customerId);
        if (passwordHash != null)
            Db.update("UPDATE customer SET customerPassword=? WHERE customerID=?", passwordHash, customerId);
    }

    public java.util.List<Map<String, Object>> bookingOptionsPets(long customerId) {
        return Db.all("SELECT petID, petName, breed FROM pet WHERE customerID = ? ORDER BY petName", customerId);
    }

    public long petCount(long customerId) {
        return Db.count("SELECT COUNT(*) FROM pet WHERE customerID = ?", customerId);
    }

    public java.util.List<Map<String, Object>> bookingOptionsServices() {
        return Db.all("SELECT serviceID, serviceName, serviceType, price, serviceDesc, outletID FROM service ORDER BY price");
    }

    public java.util.List<Map<String, Object>> bookingOptionsOutlets() {
        return Db.all("SELECT outletID, outletName, outletAddress FROM outlet ORDER BY outletName");
    }

    public java.util.List<Map<String, Object>> bookingOptionsSchedules() {
        return Db.all("SELECT scheduleID, scheduleDate, startTime, endTime, availableSlot, outletID FROM schedule " +
                "WHERE scheduleDate >= CURRENT_DATE AND availableSlot > 0 ORDER BY scheduleDate, startTime");
    }

    public java.util.List<Map<String, Object>> bookings(long customerId) {
        return Db.all(Sql.BOOKING + "WHERE p.customerID = ? ORDER BY b.bookingDate DESC", customerId);
    }

    public Map<String, Object> booking(long bookingId, long customerId) {
        return Db.one(Sql.BOOKING + "WHERE b.bookingID = ? AND p.customerID = ?", bookingId, customerId);
    }

    public void markPaymentPaid(Object paymentId, String method) {
        Db.update("UPDATE payment SET paymentMethod = ?, paymentDate = NOW(), paymentStatus = 'Paid' WHERE paymentID = ?", method, paymentId);
    }

    public void confirmPendingBooking(Object bookingId) {
        Db.update("UPDATE booking SET bookingStatus = 'Confirmed' WHERE bookingID = ? AND bookingStatus = 'Pending'", bookingId);
    }
}
