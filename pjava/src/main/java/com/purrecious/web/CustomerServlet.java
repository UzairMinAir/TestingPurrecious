package com.purrecious.web;

import com.purrecious.util.Db;
import com.purrecious.util.Json;
import com.purrecious.util.Sql;
import org.mindrot.jbcrypt.BCrypt;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** All /customer/* pages. */
@WebServlet("/customer/*")
public class CustomerServlet extends BaseServlet {
    private static final List<String> METHODS = Arrays.asList("Online Banking", "Debit / Credit Card", "E-Wallet (Touch 'n Go)");

    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        switch (path(rq)) {
            case "/dashboard": dashboard(rq, rs); break;
            case "/pets":      rq.setAttribute("pets", Db.all("SELECT * FROM pet WHERE customerID = ? ORDER BY petID", uid(rq))); view(rq, rs, "customer/pets"); break;
            case "/pet-form":  petFormGet(rq, rs); break;
            case "/services":  services(rq, rs); break;
            case "/account":   rq.setAttribute("c", Db.one("SELECT * FROM customer WHERE customerID = ?", uid(rq))); view(rq, rs, "customer/account"); break;
            case "/book":      bookForm(rq, rs, null); break;
            case "/payment":   payment(rq, rs, false); break;
            case "/bookings":  rq.setAttribute("rows", Db.all(Sql.BOOKING + "WHERE p.customerID = ? ORDER BY b.bookingDate DESC", uid(rq))); view(rq, rs, "customer/bookings"); break;
            case "/booking":   bookingView(rq, rs, false); break;
            default: rs.sendError(404);
        }
    }

    @Override
    protected void doPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        switch (path(rq)) {
            case "/pet-form": petFormPost(rq, rs); break;
            case "/account":  accountPost(rq, rs); break;
            case "/book":     bookPost(rq, rs); break;
            case "/payment":  payment(rq, rs, true); break;
            case "/booking":  bookingView(rq, rs, true); break;
            default: rs.sendError(404);
        }
    }

    // ------------------------------------------------------------------ dashboard
    private void dashboard(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = uid(rq);
        rq.setAttribute("pets", Db.count("SELECT COUNT(*) FROM pet WHERE customerID = ?", id));
        rq.setAttribute("nActive", Db.count("SELECT COUNT(*) FROM booking b JOIN pet p ON b.petID = p.petID WHERE p.customerID = ? AND b.bookingStatus IN ('Pending','Confirmed')", id));
        rq.setAttribute("groom", Db.count("SELECT COUNT(*) FROM booking b JOIN pet p ON b.petID = p.petID JOIN service s ON b.serviceID = s.serviceID " +
                "WHERE p.customerID = ? AND s.serviceType = 'Grooming' AND b.bookingStatus = 'Completed'", id));
        rq.setAttribute("spent", Db.sum("SELECT COALESCE(SUM(pay.amount),0) FROM booking b JOIN pet p ON b.petID = p.petID JOIN payment pay ON b.paymentID = pay.paymentID " +
                "WHERE p.customerID = ? AND pay.paymentStatus = 'Paid'", id));
        rq.setAttribute("next", Db.one(Sql.BOOKING + "WHERE p.customerID = ? AND b.bookingStatus IN ('Pending','Confirmed') AND b.checkInDate >= CURRENT_DATE " +
                "ORDER BY b.checkInDate, sc.startTime LIMIT 1", id));
        view(rq, rs, "customer/dashboard");
    }

    // ------------------------------------------------------------------ pets
    private void petFormGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = lng(rq, "id");
        Map<String, Object> pet = id > 0 ? Db.one("SELECT * FROM pet WHERE petID = ? AND customerID = ?", id, uid(rq)) : null;
        if (id > 0 && pet == null) { flash(rq, "Cat not found.", "error"); go(rq, rs, "/customer/pets"); return; }
        rq.setAttribute("pet", pet);
        view(rq, rs, "customer/pet-form");
    }

    private void petFormPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = lng(rq, "id"), cid = uid(rq);
        String name = p(rq, "petName"), breed = p(rq, "breed"), notes = p(rq, "notes");
        String vacc = "Overdue".equals(p(rq, "vaccinationStatus")) ? "Overdue" : "Up to date";
        int age = num(rq, "age"); double w = dbl(rq, "weight");
        List<String> errors = new ArrayList<>();
        if (name.isEmpty()) errors.add("Please enter your cat's name.");
        if (breed.isEmpty()) errors.add("Please enter the breed.");
        if (age < 0 || age > 40) errors.add("Age must be between 0 and 40 years.");
        if (w <= 0 || w > 30) errors.add("Weight must be between 0.1 and 30 kg.");
        if (id > 0 && Db.one("SELECT 1 FROM pet WHERE petID = ? AND customerID = ?", id, cid) == null) { go(rq, rs, "/customer/pets"); return; }
        if (errors.isEmpty()) {
            if (id > 0) {
                Db.update("UPDATE pet SET petName=?, breed=?, age=?, weight=?, vaccinationStatus=?, notes=? WHERE petID=? AND customerID=?", name, breed, age, w, vacc, notes, id, cid);
                flash(rq, "Cat details updated.");
            } else {
                Db.insert("INSERT INTO pet (petName, breed, age, weight, vaccinationStatus, notes, customerID) VALUES (?,?,?,?,?,?,?)", name, breed, age, w, vacc, notes, cid);
                flash(rq, name + " was added to your cats.");
            }
            go(rq, rs, "/customer/pets");
            return;
        }
        Map<String, Object> pet = new HashMap<>();
        pet.put("petID", id); pet.put("petName", name); pet.put("breed", breed); pet.put("age", age); pet.put("weight", w); pet.put("vaccinationStatus", vacc); pet.put("notes", notes);
        rq.setAttribute("pet", pet); rq.setAttribute("errors", errors);
        view(rq, rs, "customer/pet-form");
    }

    // ------------------------------------------------------------------ services + account
    private void services(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        rq.setAttribute("services", Db.all("SELECT * FROM service ORDER BY serviceType, price"));
        rq.setAttribute("outlets", Db.all("SELECT * FROM outlet"));
        rq.setAttribute("schedules", Db.all("SELECT sc.*, o.outletName FROM schedule sc JOIN outlet o ON sc.outletID = o.outletID WHERE sc.scheduleDate >= CURRENT_DATE ORDER BY sc.scheduleDate, sc.startTime"));
        view(rq, rs, "customer/services");
    }

    private void accountPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = uid(rq);
        String name = p(rq, "name"), email = p(rq, "email").toLowerCase(), phone = p(rq, "phone"), addr = p(rq, "address"), pw = rq.getParameter("new_password") == null ? "" : rq.getParameter("new_password");
        List<String> errors = new ArrayList<>();
        if (name.isEmpty()) errors.add("Name cannot be empty.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) errors.add("Please enter a valid email.");
        if (!phone.matches("^[0-9+\\-\\s]{8,20}$")) errors.add("Please enter a valid phone number.");
        if (!pw.isEmpty() && pw.length() < 6) errors.add("New password must be at least 6 characters.");
        if (errors.isEmpty() && Db.count("SELECT (SELECT COUNT(*) FROM customer WHERE customerEmail = ? AND customerID <> ?) + (SELECT COUNT(*) FROM staff WHERE staffEmail = ?)", email, id, email) > 0)
            errors.add("That email is used by another account.");
        if (errors.isEmpty()) {
            Db.update("UPDATE customer SET customerName=?, customerEmail=?, customerPhone=?, customerAddress=? WHERE customerID=?", name, email, phone, addr, id);
            if (!pw.isEmpty()) Db.update("UPDATE customer SET customerPassword=? WHERE customerID=?", BCrypt.hashpw(pw, BCrypt.gensalt(10)), id);
            rq.getSession().setAttribute("name", name);
            flash(rq, "Account details updated.");
            go(rq, rs, "/customer/account");
            return;
        }
        Map<String, Object> c = new HashMap<>();
        c.put("customerName", name); c.put("customerEmail", email); c.put("customerPhone", phone); c.put("customerAddress", addr);
        rq.setAttribute("c", c); rq.setAttribute("errors", errors);
        view(rq, rs, "customer/account");
    }

    // ------------------------------------------------------------------ booking wizard
    private void bookForm(HttpServletRequest rq, HttpServletResponse rs, String error) throws ServletException, IOException {
        rq.setAttribute("petsJson", Json.of(Db.all("SELECT petID, petName, breed FROM pet WHERE customerID = ? ORDER BY petName", uid(rq))));
        rq.setAttribute("hasPets", Db.count("SELECT COUNT(*) FROM pet WHERE customerID = ?", uid(rq)) > 0);
        rq.setAttribute("servicesJson", Json.of(Db.all("SELECT serviceID, serviceName, serviceType, price, serviceDesc, outletID FROM service ORDER BY price")));
        rq.setAttribute("outletsJson", Json.of(Db.all("SELECT outletID, outletName, outletAddress FROM outlet ORDER BY outletName")));
        rq.setAttribute("schedulesJson", Json.of(Db.all("SELECT scheduleID, scheduleDate, startTime, endTime, availableSlot, outletID FROM schedule " +
                "WHERE scheduleDate >= CURRENT_DATE AND availableSlot > 0 ORDER BY scheduleDate, startTime")));
        rq.setAttribute("preService", lng(rq, "service"));
        rq.setAttribute("prePet", lng(rq, "pet"));
        rq.setAttribute("error", error);
        view(rq, rs, "customer/book");
    }

    private static class BookingError extends Exception { BookingError(String m) { super(m); } }

    private void bookPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long sid = lng(rq, "service_id"), pid = lng(rq, "pet_id"), schid = lng(rq, "schedule_id"), cid = uid(rq);
        String out = p(rq, "check_out");
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                Map<String, Object> svc = Db.one(c, "SELECT * FROM service WHERE serviceID = ?", sid);
                Map<String, Object> pet = Db.one(c, "SELECT * FROM pet WHERE petID = ? AND customerID = ?", pid, cid);
                if (svc == null || pet == null) throw new BookingError("Please choose a service and one of your cats.");
                Map<String, Object> sc = Db.one(c, "SELECT * FROM schedule WHERE scheduleID = ? FOR UPDATE", schid);
                LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));
                if (sc == null || ((java.sql.Date) sc.get("scheduleDate")).toLocalDate().isBefore(today)) throw new BookingError("Please choose a valid schedule.");
                if (((Number) sc.get("availableSlot")).intValue() < 1) throw new BookingError("Sorry, that schedule just became full. Please pick another.");
                if (svc.get("outletID") != null && ((Number) svc.get("outletID")).longValue() != ((Number) sc.get("outletID")).longValue())
                    throw new BookingError("That service is not offered at the chosen branch.");

                LocalDate in = ((java.sql.Date) sc.get("scheduleDate")).toLocalDate();
                BigDecimal total = (BigDecimal) svc.get("price");
                java.sql.Date checkout = null;
                if ("Boarding".equals(svc.get("serviceType"))) {
                    LocalDate o;
                    try { o = LocalDate.parse(out); } catch (Exception e) { throw new BookingError("Check-out date must be after the check-in date."); }
                    long nights = ChronoUnit.DAYS.between(in, o);
                    if (nights < 1) throw new BookingError("Check-out date must be after the check-in date.");
                    total = total.multiply(BigDecimal.valueOf(nights));
                    checkout = java.sql.Date.valueOf(o);
                }
                long payId = Db.insert(c, "INSERT INTO payment (amount, paymentStatus) VALUES (?, 'Pending')", total);
                Timestamp appt = Timestamp.valueOf(LocalDateTime.of(in, ((java.sql.Time) sc.get("startTime")).toLocalTime()));
                long bid = Db.insert(c, "INSERT INTO booking (appointmentDate, checkInDate, checkOutDate, totalAmount, bookingStatus, petID, serviceID, paymentID, scheduleID) " +
                        "VALUES (?,?,?,?, 'Pending', ?,?,?,?)", appt, java.sql.Date.valueOf(in), checkout, total, pid, sid, payId, schid);
                Db.update(c, "UPDATE schedule SET availableSlot = availableSlot - 1 WHERE scheduleID = ?", schid);
                c.commit();
                go(rq, rs, "/customer/payment?id=" + bid);
            } catch (BookingError e) {
                c.rollback();
                bookForm(rq, rs, e.getMessage());
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (java.sql.SQLException e) { throw new Db.DbException(e); }
    }

    // ------------------------------------------------------------------ payment
    private void payment(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        Map<String, Object> b = Db.one(Sql.BOOKING + "WHERE b.bookingID = ? AND p.customerID = ?", lng(rq, "id"), uid(rq));
        if (b == null) { flash(rq, "Booking not found.", "error"); go(rq, rs, "/customer/bookings"); return; }
        if ("Paid".equals(b.get("paymentStatus"))) { go(rq, rs, "/receipt?booking=" + b.get("bookingID")); return; }
        if ("Cancelled".equals(b.get("bookingStatus"))) { flash(rq, "This booking was cancelled.", "error"); go(rq, rs, "/customer/bookings"); return; }
        if (post) {
            String m = p(rq, "method");
            if (METHODS.contains(m)) {
                // Payment gateway is simulated for this assignment: a real gateway would be called here.
                Db.update("UPDATE payment SET paymentMethod = ?, paymentDate = NOW(), paymentStatus = 'Paid' WHERE paymentID = ?", m, b.get("paymentID"));
                Db.update("UPDATE booking SET bookingStatus = 'Confirmed' WHERE bookingID = ? AND bookingStatus = 'Pending'", b.get("bookingID"));
                flash(rq, "Payment successful. Your booking is confirmed!");
                go(rq, rs, "/receipt?booking=" + b.get("bookingID"));
                return;
            }
            rq.setAttribute("error", "Please select a payment method.");
        }
        rq.setAttribute("b", b); rq.setAttribute("methods", METHODS);
        view(rq, rs, "customer/payment");
    }

    // ------------------------------------------------------------------ booking detail / cancel
    private void bookingView(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        Map<String, Object> b = Db.one(Sql.BOOKING + "WHERE b.bookingID = ? AND p.customerID = ?", lng(rq, "id"), uid(rq));
        if (b == null) { flash(rq, "Booking not found.", "error"); go(rq, rs, "/customer/bookings"); return; }
        if (post && "cancel".equals(p(rq, "action"))) {
            String st = (String) b.get("bookingStatus");
            if (("Pending".equals(st) || "Confirmed".equals(st)) && Sql.cancelBooking(((Number) b.get("bookingID")).longValue()))
                flash(rq, "Booking cancelled." + ("Paid".equals(b.get("paymentStatus")) ? " Our staff will contact you about your refund." : ""));
            else flash(rq, "This booking can no longer be cancelled.", "error");
            go(rq, rs, "/customer/booking?id=" + b.get("bookingID"));
            return;
        }
        rq.setAttribute("b", b);
        view(rq, rs, "customer/booking");
    }
}
