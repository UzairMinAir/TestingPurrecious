package com.purrecious.web;

import com.purrecious.util.Db;
import com.purrecious.util.Sql;
import org.mindrot.jbcrypt.BCrypt;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.Connection;
import java.util.*;

/** All /staff/* pages. */
@WebServlet("/staff/*")
public class StaffServlet extends BaseServlet {
    private static final List<String> STATUSES = Arrays.asList("Pending", "Confirmed", "Completed", "Cancelled");
    private static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String pth = path(rq);
        if (pth.equals("/staff-accounts") && !adminOk(rq, rs)) return;
        switch (pth) {
            case "/dashboard":      dashboard(rq, rs); break;
            case "/customers":      customers(rq, rs, false); break;
            case "/pets":           pets(rq, rs, false); break;
            case "/bookings":       bookings(rq, rs, false); break;
            case "/payments":       payments(rq, rs); break;
            case "/schedules":      schedules(rq, rs, false); break;
            case "/outlets":        outlets(rq, rs, false); break;
            case "/services":       services(rq, rs, false); break;
            case "/staff-accounts": staffAccounts(rq, rs, false); break;
            default: rs.sendError(404);
        }
    }

    @Override
    protected void doPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String pth = path(rq);
        if (pth.equals("/staff-accounts") && !adminOk(rq, rs)) return;
        switch (pth) {
            case "/customers":      customers(rq, rs, true); break;
            case "/pets":           pets(rq, rs, true); break;
            case "/bookings":       bookings(rq, rs, true); break;
            case "/schedules":      schedules(rq, rs, true); break;
            case "/outlets":        outlets(rq, rs, true); break;
            case "/services":       services(rq, rs, true); break;
            case "/staff-accounts": staffAccounts(rq, rs, true); break;
            default: rs.sendError(404);
        }
    }

    private boolean adminOk(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        if (isAdmin(rq)) return true;
        flash(rq, "Only an Admin can open that page.", "error");
        go(rq, rs, "/staff/dashboard");
        return false;
    }
    private String like(String q) { return "%" + q + "%"; }
    private String digits(String q) { String d = q.replaceAll("\\D", ""); return d.isEmpty() ? "#none#" : "%" + d + "%"; }
    private String enc(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return ""; } }

    // ------------------------------------------------------------------ dashboard
    private void dashboard(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        rq.setAttribute("nCustomers", Db.count("SELECT COUNT(*) FROM customer"));
        rq.setAttribute("nPets", Db.count("SELECT COUNT(*) FROM pet"));
        rq.setAttribute("nActive", Db.count("SELECT COUNT(*) FROM booking WHERE bookingStatus IN ('Pending','Confirmed')"));
        rq.setAttribute("nIn", Db.count("SELECT COUNT(*) FROM booking WHERE checkInDate = CURRENT_DATE AND bookingStatus <> 'Cancelled'"));
        rq.setAttribute("nOut", Db.count("SELECT COUNT(*) FROM booking WHERE checkOutDate = CURRENT_DATE AND bookingStatus <> 'Cancelled'"));
        rq.setAttribute("nPending", Db.count("SELECT COUNT(*) FROM payment pay JOIN booking b ON b.paymentID = pay.paymentID WHERE pay.paymentStatus = 'Pending' AND b.bookingStatus <> 'Cancelled'"));
        rq.setAttribute("recent", Db.all(Sql.BOOKING + "ORDER BY b.bookingDate DESC LIMIT 5"));
        rq.setAttribute("today", Db.all("SELECT sc.*, o.outletName FROM schedule sc JOIN outlet o ON sc.outletID = o.outletID WHERE sc.scheduleDate = CURRENT_DATE ORDER BY sc.startTime"));
        view(rq, rs, "staff/dashboard");
    }

    // ------------------------------------------------------------------ customers
    private void customers(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post && edit > 0) {
            String name = p(rq, "name"), email = p(rq, "email").toLowerCase(), phone = p(rq, "phone"), addr = p(rq, "address"), pw = rq.getParameter("new_password") == null ? "" : rq.getParameter("new_password");
            if (name.isEmpty() || !email.matches(EMAIL) || phone.isEmpty()) flash(rq, "Name, a valid email and phone are required.", "error");
            else if (Db.count("SELECT (SELECT COUNT(*) FROM customer WHERE customerEmail = ? AND customerID <> ?) + (SELECT COUNT(*) FROM staff WHERE staffEmail = ?)", email, edit, email) > 0) flash(rq, "That email is already in use.", "error");
            else if (!pw.isEmpty() && pw.length() < 6) flash(rq, "New password must be at least 6 characters.", "error");
            else {
                Db.update("UPDATE customer SET customerName=?, customerEmail=?, customerPhone=?, customerAddress=? WHERE customerID=?", name, email, phone, addr, edit);
                if (!pw.isEmpty()) Db.update("UPDATE customer SET customerPassword=? WHERE customerID=?", BCrypt.hashpw(pw, BCrypt.gensalt(10)), edit);
                flash(rq, "Customer record updated.");
                go(rq, rs, "/staff/customers");
                return;
            }
            go(rq, rs, "/staff/customers?edit=" + edit);
            return;
        }
        String q = p(rq, "q");
        rq.setAttribute("q", q);
        rq.setAttribute("c", edit > 0 ? Db.one("SELECT * FROM customer WHERE customerID = ?", edit) : null);
        rq.setAttribute("rows", Db.all("SELECT c.*, (SELECT COUNT(*) FROM pet WHERE customerID = c.customerID) pets, " +
                "(SELECT COUNT(*) FROM booking b JOIN pet p ON b.petID = p.petID WHERE p.customerID = c.customerID) bookings " +
                "FROM customer c WHERE c.customerName LIKE ? OR c.customerEmail LIKE ? OR c.customerPhone LIKE ? ORDER BY c.customerName", like(q), like(q), like(q)));
        view(rq, rs, "staff/customers");
    }

    // ------------------------------------------------------------------ pets
    private void pets(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long view = lng(rq, "view"), edit = lng(rq, "edit"), id = view > 0 ? view : edit;
        if (post && edit > 0) {
            int age = num(rq, "age"); double w = dbl(rq, "weight");
            if (p(rq, "petName").isEmpty() || p(rq, "breed").isEmpty() || age < 0 || w <= 0) { flash(rq, "Please fill in name, breed, a valid age and weight.", "error"); go(rq, rs, "/staff/pets?edit=" + edit); return; }
            Db.update("UPDATE pet SET petName=?, breed=?, age=?, weight=?, vaccinationStatus=?, notes=? WHERE petID=?",
                    p(rq, "petName"), p(rq, "breed"), age, w, "Overdue".equals(p(rq, "vaccinationStatus")) ? "Overdue" : "Up to date", p(rq, "notes"), edit);
            flash(rq, "Pet record updated.");
            go(rq, rs, "/staff/pets");
            return;
        }
        String q = p(rq, "q");
        rq.setAttribute("q", q);
        rq.setAttribute("readonly", view > 0);
        rq.setAttribute("p", id > 0 ? Db.one("SELECT p.*, c.customerName FROM pet p JOIN customer c ON p.customerID = c.customerID WHERE p.petID = ?", id) : null);
        rq.setAttribute("rows", Db.all("SELECT p.*, c.customerName FROM pet p JOIN customer c ON p.customerID = c.customerID " +
                "WHERE p.petName LIKE ? OR p.breed LIKE ? OR c.customerName LIKE ? ORDER BY p.petID", like(q), like(q), like(q)));
        view(rq, rs, "staff/pets");
    }

    // ------------------------------------------------------------------ bookings
    private void bookings(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        String q = p(rq, "q"), st = p(rq, "status");
        if (post) {
            long bid = lng(rq, "booking_id"); String nu = p(rq, "newStatus");
            Map<String, Object> b = Db.one("SELECT bookingStatus FROM booking WHERE bookingID = ?", bid);
            if (b == null || !STATUSES.contains(nu)) flash(rq, "Invalid request.", "error");
            else if (b.get("bookingStatus").equals(nu)) flash(rq, "Status is already " + nu + ".", "error");
            else if (nu.equals("Cancelled")) { if (Sql.cancelBooking(bid)) flash(rq, "BK" + bid + " cancelled and slot released."); else flash(rq, "That booking cannot be cancelled.", "error"); }
            else if (b.get("bookingStatus").equals("Cancelled")) flash(rq, "Cancelled bookings cannot be reopened. Ask the customer to book again.", "error");
            else { Db.update("UPDATE booking SET bookingStatus = ?, staffID = ? WHERE bookingID = ?", nu, uid(rq), bid); flash(rq, "BK" + bid + " marked " + nu + "."); }
            go(rq, rs, "/staff/bookings?q=" + enc(q) + "&status=" + enc(st));
            return;
        }
        String sql = Sql.BOOKING + "WHERE (c.customerName LIKE ? OR p.petName LIKE ? OR s.serviceName LIKE ? OR CAST(b.bookingID AS TEXT) LIKE ?)";
        List<Object> args = new ArrayList<>(Arrays.asList(like(q), like(q), like(q), digits(q)));
        if (STATUSES.contains(st)) { sql += " AND b.bookingStatus = ?"; args.add(st); }
        rq.setAttribute("q", q); rq.setAttribute("status", st); rq.setAttribute("statuses", STATUSES);
        rq.setAttribute("rows", Db.all(sql + " ORDER BY b.checkInDate DESC, b.bookingID DESC", args.toArray()));
        view(rq, rs, "staff/bookings");
    }

    // ------------------------------------------------------------------ payments
    private void payments(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String q = p(rq, "q");
        rq.setAttribute("q", q);
        rq.setAttribute("collected", Db.sum("SELECT COALESCE(SUM(amount),0) FROM payment WHERE paymentStatus = 'Paid'"));
        rq.setAttribute("pending", Db.sum("SELECT COALESCE(SUM(pay.amount),0) FROM payment pay JOIN booking b ON b.paymentID = pay.paymentID WHERE pay.paymentStatus = 'Pending' AND b.bookingStatus <> 'Cancelled'"));
        rq.setAttribute("total", Db.count("SELECT COUNT(*) FROM payment"));
        rq.setAttribute("rows", Db.all(Sql.BOOKING + "WHERE c.customerName LIKE ? OR CAST(b.bookingID AS TEXT) LIKE ? OR CAST(pay.paymentID AS TEXT) LIKE ? ORDER BY pay.paymentID DESC", like(q), digits(q), digits(q)));
        view(rq, rs, "staff/payments");
    }

    // ------------------------------------------------------------------ schedules
    private void schedules(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            if ("delete".equals(p(rq, "action"))) {
                try { Db.update("DELETE FROM schedule WHERE scheduleID = ?", lng(rq, "id")); flash(rq, "Schedule deleted."); }
                catch (Db.DbException e) { flash(rq, "This schedule already has bookings and cannot be deleted. Set its slots to 0 instead.", "error"); }
                go(rq, rs, "/staff/schedules");
                return;
            }
            long id = lng(rq, "id"), out = lng(rq, "outletID"); int tot = num(rq, "totalSlot");
            String date = p(rq, "scheduleDate"), st = time(p(rq, "startTime")), en = time(p(rq, "endTime"));
            String back = "/staff/schedules?" + (id > 0 ? "edit=" + id : "new=1");
            if (!date.matches("\\d{4}-\\d{2}-\\d{2}") || !st.matches("\\d{2}:\\d{2}:\\d{2}") || !en.matches("\\d{2}:\\d{2}:\\d{2}") || tot < 1 || Db.one("SELECT 1 FROM outlet WHERE outletID = ?", out) == null)
                { flash(rq, "Please complete all fields (slots must be at least 1).", "error"); go(rq, rs, back); return; }
            if (en.compareTo(st) <= 0) { flash(rq, "End time must be after start time.", "error"); go(rq, rs, back); return; }
            if (id > 0) {
                Map<String, Object> old = Db.one("SELECT * FROM schedule WHERE scheduleID = ?", id);
                int booked = ((Number) old.get("totalSlot")).intValue() - ((Number) old.get("availableSlot")).intValue();
                if (tot < booked) { flash(rq, booked + " slots are already booked, so total slots can't go below " + booked + ".", "error"); go(rq, rs, back); return; }
                Db.update("UPDATE schedule SET scheduleDate=?, startTime=?, endTime=?, totalSlot=?, availableSlot=?, outletID=? WHERE scheduleID=?", date, st, en, tot, tot - booked, out, id);
                flash(rq, "Schedule updated.");
            } else {
                Db.insert("INSERT INTO schedule (scheduleDate, startTime, endTime, totalSlot, availableSlot, outletID) VALUES (?,?,?,?,?,?)", date, st, en, tot, tot, out);
                flash(rq, "Schedule created.");
            }
            go(rq, rs, "/staff/schedules");
            return;
        }
        String q = p(rq, "q");
        rq.setAttribute("q", q);
        rq.setAttribute("s", edit > 0 ? Db.one("SELECT * FROM schedule WHERE scheduleID = ?", edit) : null);
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("outlets", Db.all("SELECT outletID, outletName FROM outlet ORDER BY outletName"));
        rq.setAttribute("rows", Db.all("SELECT sc.*, o.outletName, ROUND(sc.availableSlot / sc.totalSlot * 100) pct FROM schedule sc JOIN outlet o ON sc.outletID = o.outletID " +
                "WHERE o.outletName LIKE ? OR CAST(sc.scheduleDate AS TEXT) LIKE ? ORDER BY sc.scheduleDate DESC, sc.startTime", like(q), like(q)));
        view(rq, rs, "staff/schedules");
    }

    // ------------------------------------------------------------------ outlets
    private void outlets(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            if ("delete".equals(p(rq, "action"))) {
                try { Db.update("DELETE FROM outlet WHERE outletID = ?", lng(rq, "id")); flash(rq, "Outlet deleted."); }
                catch (Db.DbException e) { flash(rq, "This outlet has schedules with bookings and cannot be deleted.", "error"); }
                go(rq, rs, "/staff/outlets");
                return;
            }
            long id = lng(rq, "id");
            String n = p(rq, "outletName"), a = p(rq, "outletAddress"), ph = p(rq, "outletPhone"), em = p(rq, "outletEmail");
            if (n.isEmpty() || a.isEmpty() || ph.isEmpty() || !em.matches(EMAIL)) { flash(rq, "Please fill in every field with a valid email.", "error"); go(rq, rs, "/staff/outlets?" + (id > 0 ? "edit=" + id : "new=1")); return; }
            if (id > 0) { Db.update("UPDATE outlet SET outletName=?, outletAddress=?, outletPhone=?, outletEmail=? WHERE outletID=?", n, a, ph, em, id); flash(rq, "Outlet updated."); }
            else { Db.insert("INSERT INTO outlet (outletName, outletAddress, outletPhone, outletEmail) VALUES (?,?,?,?)", n, a, ph, em); flash(rq, "Outlet created."); }
            go(rq, rs, "/staff/outlets");
            return;
        }
        rq.setAttribute("o", edit > 0 ? Db.one("SELECT * FROM outlet WHERE outletID = ?", edit) : null);
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("rows", Db.all("SELECT * FROM outlet ORDER BY outletName"));
        view(rq, rs, "staff/outlets");
    }

    // ------------------------------------------------------------------ services (Boarding / Grooming)
    private void services(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            if ("delete".equals(p(rq, "action"))) {
                try { Db.update("DELETE FROM service WHERE serviceID = ?", lng(rq, "id")); flash(rq, "Service deleted."); }
                catch (Db.DbException e) { flash(rq, "This service has bookings and cannot be deleted.", "error"); }
                go(rq, rs, "/staff/services");
                return;
            }
            long id = lng(rq, "id"), outlet = lng(rq, "outletID");
            String type = "Grooming".equals(p(rq, "serviceType")) ? "Grooming" : "Boarding", name = p(rq, "serviceName"), desc = p(rq, "serviceDesc");
            double price = dbl(rq, "price");
            if (name.isEmpty() || price <= 0) { flash(rq, "Please enter a service name and a price above 0.", "error"); go(rq, rs, "/staff/services?" + (id > 0 ? "edit=" + id : "new=1")); return; }
            try (Connection c = Db.get()) {
                c.setAutoCommit(false);
                try {
                    Object outletVal = outlet > 0 ? (Object) outlet : null;
                    if (id > 0) {
                        Db.update(c, "UPDATE service SET serviceName=?, price=?, serviceDesc=?, outletID=?, staffID=? WHERE serviceID=?", name, price, desc, outletVal, uid(rq), id);
                        type = (String) Db.one(c, "SELECT serviceType FROM service WHERE serviceID = ?", id).get("serviceType");
                    } else {
                        id = Db.insert(c, "INSERT INTO service (serviceName, serviceType, price, serviceDesc, staffID, outletID) VALUES (?,?,?,?,?,?)", name, type, price, desc, uid(rq), outletVal);
                    }
                    if (type.equals("Boarding"))
                        Db.update(c, "INSERT INTO boarding (serviceID, boardingType, roomType) VALUES (?,?,?) ON CONFLICT (serviceID) DO UPDATE SET boardingType = EXCLUDED.boardingType, roomType = EXCLUDED.roomType",
                                id, p(rq, "boardingType").isEmpty() ? "Standard" : p(rq, "boardingType"), p(rq, "roomType").isEmpty() ? name : p(rq, "roomType"));
                    else
                        Db.update(c, "INSERT INTO grooming (serviceID, groomingType, serviceDetails) VALUES (?,?,?) ON CONFLICT (serviceID) DO UPDATE SET groomingType = EXCLUDED.groomingType, serviceDetails = EXCLUDED.serviceDetails",
                                id, p(rq, "groomingType").isEmpty() ? "Basic" : p(rq, "groomingType"), p(rq, "serviceDetails"));
                    c.commit();
                    flash(rq, "Service saved.");
                } catch (RuntimeException e) { c.rollback(); flash(rq, "Could not save the service.", "error"); }
            } catch (java.sql.SQLException e) { throw new Db.DbException(e); }
            go(rq, rs, "/staff/services");
            return;
        }
        Map<String, Object> s = edit > 0 ? Db.one("SELECT s.*, b.boardingType, b.roomType, g.groomingType, g.serviceDetails FROM service s " +
                "LEFT JOIN boarding b ON b.serviceID = s.serviceID LEFT JOIN grooming g ON g.serviceID = s.serviceID WHERE s.serviceID = ?", edit) : null;
        rq.setAttribute("s", s);
        rq.setAttribute("curType", s != null ? s.get("serviceType") : "Boarding");
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("outlets", Db.all("SELECT outletID, outletName FROM outlet ORDER BY outletName"));
        rq.setAttribute("rows", Db.all("SELECT s.*, o.outletName, st.staffName FROM service s LEFT JOIN outlet o ON s.outletID = o.outletID LEFT JOIN staff st ON s.staffID = st.staffID ORDER BY s.serviceType, s.price"));
        view(rq, rs, "staff/services");
    }

    // ------------------------------------------------------------------ staff accounts (Admin only)
    private void staffAccounts(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            long id = lng(rq, "id");
            if ("delete".equals(p(rq, "action"))) {
                if (id == uid(rq)) flash(rq, "You can't delete your own account.", "error");
                else { try { Db.update("DELETE FROM staff WHERE staffID = ?", id); flash(rq, "Staff account deleted."); } catch (Db.DbException e) { flash(rq, "Could not delete that account.", "error"); } }
                go(rq, rs, "/staff/staff-accounts");
                return;
            }
            String name = p(rq, "staffName"), email = p(rq, "staffEmail").toLowerCase(), phone = p(rq, "staffPhone"), pos = p(rq, "position");
            String acc = "Admin".equals(p(rq, "accessLevel")) ? "Admin" : "Staff", pw = rq.getParameter("password") == null ? "" : rq.getParameter("password");
            long sup = lng(rq, "supervisorID"); Object supVal = sup > 0 ? (Object) sup : null;
            String err = "";
            if (name.isEmpty() || phone.isEmpty() || pos.isEmpty() || !email.matches(EMAIL)) err = "Please fill in name, position, phone and a valid email.";
            else if (id == 0 && pw.length() < 6) err = "Password must be at least 6 characters.";
            else if (!pw.isEmpty() && pw.length() < 6) err = "New password must be at least 6 characters.";
            else if (sup > 0 && sup == id) err = "A staff member cannot supervise themselves.";
            else if (Db.count("SELECT (SELECT COUNT(*) FROM staff WHERE staffEmail = ? AND staffID <> ?) + (SELECT COUNT(*) FROM customer WHERE customerEmail = ?)", email, id, email) > 0) err = "That email is already in use.";
            if (!err.isEmpty()) { flash(rq, err, "error"); go(rq, rs, "/staff/staff-accounts?" + (id > 0 ? "edit=" + id : "new=1")); return; }
            if (id > 0) {
                Db.update("UPDATE staff SET staffName=?, staffEmail=?, staffPhone=?, position=?, accessLevel=?, supervisorID=? WHERE staffID=?", name, email, phone, pos, acc, supVal, id);
                if (!pw.isEmpty()) Db.update("UPDATE staff SET staffPassword=? WHERE staffID=?", BCrypt.hashpw(pw, BCrypt.gensalt(10)), id);
                flash(rq, "Staff account updated.");
            } else {
                Db.insert("INSERT INTO staff (staffName, staffEmail, staffPhone, position, accessLevel, supervisorID, staffPassword) VALUES (?,?,?,?,?,?,?)", name, email, phone, pos, acc, supVal, BCrypt.hashpw(pw, BCrypt.gensalt(10)));
                flash(rq, "Staff account created.");
            }
            go(rq, rs, "/staff/staff-accounts");
            return;
        }
        rq.setAttribute("s", edit > 0 ? Db.one("SELECT * FROM staff WHERE staffID = ?", edit) : null);
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("all", Db.all("SELECT staffID, staffName FROM staff ORDER BY staffName"));
        rq.setAttribute("rows", Db.all("SELECT s.*, sup.staffName supName FROM staff s LEFT JOIN staff sup ON s.supervisorID = sup.staffID ORDER BY s.staffID"));
        view(rq, rs, "staff/staff-accounts");
    }
}
