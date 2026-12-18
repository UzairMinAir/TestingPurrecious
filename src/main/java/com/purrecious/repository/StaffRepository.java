package com.purrecious.repository;

import com.purrecious.util.Db;
import com.purrecious.util.Sql;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Queries and persistence operations for staff-managed records. */
public class StaffRepository {
    public Map<String, Object> dashboardCounts() {
        Map<String, Object> r = new java.util.HashMap<>();
        r.put("nCustomers", Db.count("SELECT COUNT(*) FROM customer"));
        r.put("nPets", Db.count("SELECT COUNT(*) FROM pet"));
        r.put("nActive", Db.count("SELECT COUNT(*) FROM booking WHERE bookingStatus IN ('Pending','Confirmed')"));
        r.put("nIn", Db.count("SELECT COUNT(*) FROM booking WHERE checkInDate = CURRENT_DATE AND bookingStatus <> 'Cancelled'"));
        r.put("nOut", Db.count("SELECT COUNT(*) FROM booking WHERE checkOutDate = CURRENT_DATE AND bookingStatus <> 'Cancelled'"));
        r.put("nPending", Db.count("SELECT COUNT(*) FROM payment pay JOIN booking b ON b.paymentID = pay.paymentID WHERE pay.paymentStatus = 'Pending' AND b.bookingStatus <> 'Cancelled'"));
        r.put("recent", Db.all(Sql.BOOKING + "ORDER BY b.bookingDate DESC LIMIT 5"));
        r.put("today", Db.all("SELECT sc.*, o.outletName FROM schedule sc JOIN outlet o ON sc.outletID = o.outletID WHERE sc.scheduleDate = CURRENT_DATE ORDER BY sc.startTime"));
        return r;
    }

    public Map<String, Object> customer(long id) { return Db.one("SELECT * FROM customer WHERE customerID = ?", id); }

    public List<Map<String, Object>> customers(String q) {
        String like = "%" + q + "%";
        return Db.all("SELECT c.*, (SELECT COUNT(*) FROM pet WHERE customerID = c.customerID) pets, " +
                "(SELECT COUNT(*) FROM booking b JOIN pet p ON b.petID = p.petID WHERE p.customerID = c.customerID) bookings " +
                "FROM customer c WHERE c.customerName LIKE ? OR c.customerEmail LIKE ? OR c.customerPhone LIKE ? ORDER BY c.customerName",
                like, like, like);
    }

    public boolean customerEmailInUse(String email, long exceptId) {
        return Db.count("SELECT (SELECT COUNT(*) FROM customer WHERE customerEmail = ? AND customerID <> ?) + " +
                "(SELECT COUNT(*) FROM staff WHERE staffEmail = ?)", email, exceptId, email) > 0;
    }

    public void updateCustomer(long id, String name, String email, String phone, String address, String passwordHash) {
        Db.update("UPDATE customer SET customerName=?, customerEmail=?, customerPhone=?, customerAddress=? WHERE customerID=?",
                name, email, phone, address, id);
        if (passwordHash != null) Db.update("UPDATE customer SET customerPassword=? WHERE customerID=?", passwordHash, id);
    }

    public Map<String, Object> pet(long id) {
        return Db.one("SELECT p.*, c.customerName FROM pet p JOIN customer c ON p.customerID = c.customerID WHERE p.petID = ?", id);
    }

    public List<Map<String, Object>> pets(String q) {
        String like = "%" + q + "%";
        return Db.all("SELECT p.*, c.customerName FROM pet p JOIN customer c ON p.customerID = c.customerID " +
                "WHERE p.petName LIKE ? OR p.breed LIKE ? OR c.customerName LIKE ? ORDER BY p.petID", like, like, like);
    }

    public void updatePet(long id, String name, String breed, int age, double weight, String vaccination, String notes) {
        Db.update("UPDATE pet SET petName=?, breed=?, age=?, weight=?, vaccinationStatus=?, notes=? WHERE petID=?",
                name, breed, age, weight, vaccination, notes, id);
    }

    public Map<String, Object> bookingStatus(long id) { return Db.one("SELECT bookingStatus FROM booking WHERE bookingID = ?", id); }

    public void updateBookingStatus(long bookingId, String status, long staffId) {
        Db.update("UPDATE booking SET bookingStatus = ?, staffID = ? WHERE bookingID = ?", status, staffId, bookingId);
    }

    public List<Map<String, Object>> bookings(String q, String status, List<String> statuses) {
        String sql = Sql.BOOKING + "WHERE (c.customerName LIKE ? OR p.petName LIKE ? OR s.serviceName LIKE ? OR CAST(b.bookingID AS TEXT) LIKE ?)";
        List<Object> args = new ArrayList<>(Arrays.asList("%" + q + "%", "%" + q + "%", "%" + q + "%", digits(q)));
        if (statuses.contains(status)) { sql += " AND b.bookingStatus = ?"; args.add(status); }
        return Db.all(sql + " ORDER BY b.checkInDate DESC, b.bookingID DESC", args.toArray());
    }

    public Map<String, Object> paymentSummary() {
        Map<String, Object> r = new java.util.HashMap<>();
        r.put("collected", Db.sum("SELECT COALESCE(SUM(amount),0) FROM payment WHERE paymentStatus = 'Paid'"));
        r.put("pending", Db.sum("SELECT COALESCE(SUM(pay.amount),0) FROM payment pay JOIN booking b ON b.paymentID = pay.paymentID WHERE pay.paymentStatus = 'Pending' AND b.bookingStatus <> 'Cancelled'"));
        r.put("total", Db.count("SELECT COUNT(*) FROM payment"));
        return r;
    }

    public List<Map<String, Object>> payments(String q) {
        return Db.all(Sql.BOOKING + "WHERE c.customerName LIKE ? OR CAST(b.bookingID AS TEXT) LIKE ? OR CAST(pay.paymentID AS TEXT) LIKE ? ORDER BY pay.paymentID DESC",
                "%" + q + "%", digits(q), digits(q));
    }

    public Map<String, Object> schedule(long id) { return Db.one("SELECT * FROM schedule WHERE scheduleID = ?", id); }
    public boolean outletExists(long id) { return Db.one("SELECT 1 FROM outlet WHERE outletID = ?", id) != null; }
    public void deleteSchedule(long id) { Db.update("DELETE FROM schedule WHERE scheduleID = ?", id); }

    public List<Map<String, Object>> scheduleOutlets() {
        return Db.all("SELECT outletID, outletName FROM outlet ORDER BY outletName");
    }

    public List<Map<String, Object>> schedules(String q) {
        String like = "%" + q + "%";
        return Db.all("SELECT sc.*, o.outletName, ROUND(sc.availableSlot / sc.totalSlot * 100) pct FROM schedule sc JOIN outlet o ON sc.outletID = o.outletID " +
                "WHERE o.outletName LIKE ? OR CAST(sc.scheduleDate AS TEXT) LIKE ? ORDER BY sc.scheduleDate DESC, sc.startTime", like, like);
    }

    public void updateSchedule(long id, String date, String start, String end, int total, int available, long outletId) {
        Db.update("UPDATE schedule SET scheduleDate=?, startTime=?, endTime=?, totalSlot=?, availableSlot=?, outletID=? WHERE scheduleID=?",
                date, start, end, total, available, outletId, id);
    }

    public void createSchedule(String date, String start, String end, int total, long outletId) {
        Db.insert("INSERT INTO schedule (scheduleDate, startTime, endTime, totalSlot, availableSlot, outletID) VALUES (?,?,?,?,?,?)",
                date, start, end, total, total, outletId);
    }

    public Map<String, Object> outlet(long id) { return Db.one("SELECT * FROM outlet WHERE outletID = ?", id); }
    public List<Map<String, Object>> outlets() { return Db.all("SELECT * FROM outlet ORDER BY outletName"); }
    public void deleteOutlet(long id) { Db.update("DELETE FROM outlet WHERE outletID = ?", id); }
    public void saveOutlet(long id, String name, String address, String phone, String email) {
        if (id > 0) Db.update("UPDATE outlet SET outletName=?, outletAddress=?, outletPhone=?, outletEmail=? WHERE outletID=?",
                name, address, phone, email, id);
        else Db.insert("INSERT INTO outlet (outletName, outletAddress, outletPhone, outletEmail) VALUES (?,?,?,?)",
                name, address, phone, email);
    }

    public Map<String, Object> serviceForm(long id) {
        return Db.one("SELECT s.*, b.boardingType, b.roomType, g.groomingType, g.serviceDetails FROM service s " +
                "LEFT JOIN boarding b ON b.serviceID = s.serviceID LEFT JOIN grooming g ON g.serviceID = s.serviceID WHERE s.serviceID = ?", id);
    }

    public List<Map<String, Object>> services() {
        return Db.all("SELECT s.*, o.outletName, st.staffName FROM service s LEFT JOIN outlet o ON s.outletID = o.outletID " +
                "LEFT JOIN staff st ON s.staffID = st.staffID ORDER BY s.serviceType, s.price");
    }

    public void deleteService(long id) { Db.update("DELETE FROM service WHERE serviceID = ?", id); }
    public Map<String, Object> serviceType(Connection c, long id) {
        return Db.one(c, "SELECT serviceType FROM service WHERE serviceID = ?", id);
    }
    public long insertService(Connection c, String name, String type, double price, String description, long staffId, Object outletId) {
        return Db.insert(c, "INSERT INTO service (serviceName, serviceType, price, serviceDesc, staffID, outletID) VALUES (?,?,?,?,?,?)",
                name, type, price, description, staffId, outletId);
    }
    public void updateService(Connection c, long id, String name, double price, String description, long staffId, Object outletId) {
        Db.update(c, "UPDATE service SET serviceName=?, price=?, serviceDesc=?, outletID=?, staffID=? WHERE serviceID=?",
                name, price, description, outletId, staffId, id);
    }
    public void saveBoardingDetails(Connection c, long id, String boardingType, String roomType) {
        Db.update(c, "INSERT INTO boarding (serviceID, boardingType, roomType) VALUES (?,?,?) ON CONFLICT (serviceID) DO UPDATE SET boardingType = EXCLUDED.boardingType, roomType = EXCLUDED.roomType",
                id, boardingType, roomType);
    }
    public void saveGroomingDetails(Connection c, long id, String groomingType, String details) {
        Db.update(c, "INSERT INTO grooming (serviceID, groomingType, serviceDetails) VALUES (?,?,?) ON CONFLICT (serviceID) DO UPDATE SET groomingType = EXCLUDED.groomingType, serviceDetails = EXCLUDED.serviceDetails",
                id, groomingType, details);
    }

    public boolean staffEmailInUse(String email, long exceptId) {
        return Db.count("SELECT (SELECT COUNT(*) FROM staff WHERE staffEmail = ? AND staffID <> ?) + " +
                "(SELECT COUNT(*) FROM customer WHERE customerEmail = ?)", email, exceptId, email) > 0;
    }
    public Map<String, Object> staffAccount(long id) { return Db.one("SELECT * FROM staff WHERE staffID = ?", id); }
    public List<Map<String, Object>> staffNames() { return Db.all("SELECT staffID, staffName FROM staff ORDER BY staffName"); }
    public List<Map<String, Object>> staffAccounts() {
        return Db.all("SELECT s.*, sup.staffName supName FROM staff s LEFT JOIN staff sup ON s.supervisorID = sup.staffID ORDER BY s.staffID");
    }
    public void deleteStaff(long id) { Db.update("DELETE FROM staff WHERE staffID = ?", id); }
    public void saveStaff(long id, String name, String email, String phone, String position, String access,
                          Object supervisor, String passwordHash) {
        if (id > 0) {
            Db.update("UPDATE staff SET staffName=?, staffEmail=?, staffPhone=?, position=?, accessLevel=?, supervisorID=? WHERE staffID=?",
                    name, email, phone, position, access, supervisor, id);
            if (passwordHash != null) Db.update("UPDATE staff SET staffPassword=? WHERE staffID=?", passwordHash, id);
        } else {
            Db.insert("INSERT INTO staff (staffName, staffEmail, staffPhone, position, accessLevel, supervisorID, staffPassword) VALUES (?,?,?,?,?,?,?)",
                    name, email, phone, position, access, supervisor, passwordHash);
        }
    }

    private String digits(String value) {
        String digits = value.replaceAll("\\D", "");
        return digits.isEmpty() ? "#none#" : "%" + digits + "%";
    }
}
