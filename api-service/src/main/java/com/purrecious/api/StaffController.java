package com.purrecious.api;

import com.purrecious.api.security.ApiPrincipal;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasRole('STAFF')")
public class StaffController {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String BOOKING =
        "SELECT b.*, p.petName, p.breed, p.customerID, c.customerName, c.customerEmail, " +
            "s.serviceName, s.serviceType, s.price, sc.scheduleDate, sc.startTime, sc.endTime, " +
            "o.outletID, o.outletName, o.outletPhone, pay.paymentStatus, pay.paymentMethod, pay.paymentDate " +
            "FROM booking b JOIN pet p ON b.petID = p.petID JOIN customer c ON p.customerID = c.customerID " +
            "JOIN service s ON b.serviceID = s.serviceID JOIN schedule sc ON b.scheduleID = sc.scheduleID " +
            "JOIN outlet o ON sc.outletID = o.outletID JOIN payment pay ON b.paymentID = pay.paymentID ";
    private static final List<String> BOOKING_STATUSES = List.of("Pending", "Confirmed", "Completed", "Cancelled");
    private final JdbcTemplate jdbc;

    public StaffController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return Map.of(
            "customers", count("SELECT COUNT(*) FROM customer"),
            "pets", count("SELECT COUNT(*) FROM pet"),
            "activeBookings", count("SELECT COUNT(*) FROM booking WHERE bookingStatus IN ('Pending','Confirmed')"),
            "checkInsToday", count("SELECT COUNT(*) FROM booking WHERE checkInDate=CURRENT_DATE AND bookingStatus<>'Cancelled'"),
            "checkOutsToday", count("SELECT COUNT(*) FROM booking WHERE checkOutDate=CURRENT_DATE AND bookingStatus<>'Cancelled'"),
            "pendingPayments", count("SELECT COUNT(*) FROM payment p JOIN booking b ON b.paymentID=p.paymentID WHERE p.paymentStatus='Pending' AND b.bookingStatus<>'Cancelled'"),
            "recentBookings", jdbc.queryForList(BOOKING + "ORDER BY b.bookingDate DESC LIMIT 5"),
            "todaySchedule", jdbc.queryForList(
                "SELECT sc.*, o.outletName FROM schedule sc JOIN outlet o ON o.outletID=sc.outletID " +
                    "WHERE sc.scheduleDate=CURRENT_DATE ORDER BY sc.startTime")
        );
    }

    @GetMapping("/customers")
    public List<Map<String, Object>> customers(@RequestParam(defaultValue = "") String q) {
        String like = "%" + q.trim() + "%";
        return jdbc.queryForList(
            "SELECT c.customerID, c.customerName, c.customerEmail, c.customerPhone, c.customerAddress, " +
                "(SELECT COUNT(*) FROM pet p WHERE p.customerID=c.customerID) AS pets, " +
                "(SELECT COUNT(*) FROM booking b JOIN pet p ON p.petID=b.petID WHERE p.customerID=c.customerID) AS bookings " +
                "FROM customer c WHERE c.customerName ILIKE ? OR c.customerEmail ILIKE ? OR c.customerPhone ILIKE ? " +
                "ORDER BY c.customerName", like, like, like
        );
    }

    @PutMapping("/customers/{customerId}")
    public Map<String, Object> updateCustomer(@PathVariable String customerId,
                                               @RequestBody Map<String, Object> body) {
        long id = ApiValues.positiveId(customerId, "customerId");
        customer(id);
        String name = ApiValues.text(body, "name");
        String email = ApiValues.text(body, "email").toLowerCase(Locale.ROOT);
        String phone = ApiValues.text(body, "phone");
        String address = ApiValues.text(body, "address");
        String password = ApiValues.text(body, "newPassword");
        if (name.isBlank() || !EMAIL.matcher(email).matches() || phone.isBlank() ||
            (!password.isEmpty() && password.length() < 6)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide a name, valid email and phone, and an optional password of at least 6 characters.");
        }
        Integer duplicate = jdbc.queryForObject(
            "SELECT (SELECT COUNT(*) FROM customer WHERE LOWER(customerEmail)=? AND customerID<>?) + " +
                "(SELECT COUNT(*) FROM staff WHERE LOWER(staffEmail)=?)", Integer.class, email, id, email);
        if (duplicate != null && duplicate > 0) throw new ApiException(HttpStatus.CONFLICT, "That email is already in use.");
        jdbc.update("UPDATE customer SET customerName=?, customerEmail=?, customerPhone=?, customerAddress=? WHERE customerID=?",
            name, email, phone, address, id);
        if (!password.isEmpty()) jdbc.update("UPDATE customer SET customerPassword=? WHERE customerID=?",
            BCrypt.hashpw(password, BCrypt.gensalt(10)), id);
        return customer(id);
    }

    @GetMapping("/pets")
    public List<Map<String, Object>> pets(@RequestParam(defaultValue = "") String q) {
        String like = "%" + q.trim() + "%";
        return jdbc.queryForList(
            "SELECT p.petID, p.petName, p.breed, p.age, p.weight, p.notes, p.vaccinationStatus, " +
                "p.customerID, c.customerName FROM pet p JOIN customer c ON c.customerID=p.customerID " +
                "WHERE p.petName ILIKE ? OR p.breed ILIKE ? OR c.customerName ILIKE ? ORDER BY p.petID",
            like, like, like
        );
    }

    @PutMapping("/pets/{petId}")
    public Map<String, Object> updatePet(@PathVariable String petId, @RequestBody Map<String, Object> body) {
        long id = ApiValues.positiveId(petId, "petId");
        Map<String, Object> existing = one("SELECT petID FROM pet WHERE petID=?", id);
        if (existing == null) throw new ApiException(HttpStatus.NOT_FOUND, "Pet not found.");
        String name = ApiValues.text(body, "petName");
        String breed = ApiValues.text(body, "breed");
        int age = ApiValues.integer(body, "age", 0, 40);
        BigDecimal weight = ApiValues.decimal(body, "weight", new BigDecimal("0.1"), new BigDecimal("30"));
        String vaccination = ApiValues.text(body, "vaccinationStatus");
        if (name.isBlank() || breed.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "petName and breed are required.");
        if (!"Overdue".equals(vaccination) && !"Up to date".equals(vaccination)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "vaccinationStatus must be 'Up to date' or 'Overdue'.");
        }
        jdbc.update("UPDATE pet SET petName=?, breed=?, age=?, weight=?, vaccinationStatus=?, notes=? WHERE petID=?",
            name, breed, age, weight, vaccination, ApiValues.text(body, "notes"), id);
        return one("SELECT p.*, c.customerName FROM pet p JOIN customer c ON c.customerID=p.customerID WHERE p.petID=?", id);
    }

    @GetMapping("/bookings")
    public List<Map<String, Object>> bookings(@RequestParam(defaultValue = "") String q,
                                               @RequestParam(defaultValue = "") String status) {
        String like = "%" + q.trim() + "%";
        String digits = q.replaceAll("\\D", "");
        String numericLike = digits.isEmpty() ? "#none#" : "%" + digits + "%";
        String sql = BOOKING + "WHERE (c.customerName ILIKE ? OR p.petName ILIKE ? OR s.serviceName ILIKE ? " +
            "OR CAST(b.bookingID AS TEXT) LIKE ?)";
        List<Object> arguments = new ArrayList<>(List.of(like, like, like, numericLike));
        if (!status.isBlank()) {
            if (!BOOKING_STATUSES.contains(status)) throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown booking status.");
            sql += " AND b.bookingStatus=?";
            arguments.add(status);
        }
        return jdbc.queryForList(sql + " ORDER BY b.checkInDate DESC, b.bookingID DESC", arguments.toArray());
    }

    @GetMapping("/bookings/{bookingId}")
    public Map<String, Object> booking(@PathVariable String bookingId) {
        long id = ApiValues.positiveId(bookingId, "bookingId");
        return required(BOOKING + "WHERE b.bookingID=?", "Booking not found.", id);
    }

    @GetMapping("/bookings/{bookingId}/receipt")
    public Map<String, Object> receipt(@PathVariable String bookingId) {
        long id = ApiValues.positiveId(bookingId, "bookingId");
        Map<String, Object> booking = required(BOOKING + "WHERE b.bookingID=?", "Booking not found.", id);
        Object status = booking.get("paymentStatus");
        if (!"Paid".equals(status) && !"Refund Pending".equals(status)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No paid receipt found for that booking.");
        }
        return booking;
    }

    @PatchMapping("/bookings/{bookingId}")
    @Transactional
    public Map<String, Object> updateBookingStatus(@AuthenticationPrincipal ApiPrincipal principal,
                                                    @PathVariable String bookingId,
                                                    @RequestBody Map<String, Object> body) {
        long id = ApiValues.positiveId(bookingId, "bookingId");
        String newStatus = ApiValues.text(body, "status");
        if (!BOOKING_STATUSES.contains(newStatus)) throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown booking status.");
        Map<String, Object> booking = required(
            "SELECT b.bookingStatus, b.scheduleID, b.paymentID, pay.paymentStatus " +
                "FROM booking b JOIN payment pay ON pay.paymentID=b.paymentID WHERE b.bookingID=? FOR UPDATE",
            "Booking not found.", id);
        String oldStatus = (String) booking.get("bookingStatus");
        if (oldStatus.equals(newStatus)) throw new ApiException(HttpStatus.CONFLICT, "Booking already has that status.");
        if ("Cancelled".equals(newStatus)) {
            cancelBooking(id, booking);
        } else {
            if ("Cancelled".equals(oldStatus)) throw new ApiException(HttpStatus.CONFLICT, "Cancelled bookings cannot be reopened.");
            jdbc.update("UPDATE booking SET bookingStatus=?, staffID=? WHERE bookingID=?", newStatus, principal.id(), id);
        }
        return one(BOOKING + "WHERE b.bookingID=?", id);
    }

    @GetMapping("/payments")
    public Map<String, Object> payments(@RequestParam(defaultValue = "") String q) {
        String like = "%" + q.trim() + "%";
        String digits = q.replaceAll("\\D", "");
        String numericLike = digits.isEmpty() ? "#none#" : "%" + digits + "%";
        return Map.of(
            "collected", jdbc.queryForObject("SELECT COALESCE(SUM(amount),0) FROM payment WHERE paymentStatus='Paid'", BigDecimal.class),
            "pending", jdbc.queryForObject(
                "SELECT COALESCE(SUM(p.amount),0) FROM payment p JOIN booking b ON b.paymentID=p.paymentID " +
                    "WHERE p.paymentStatus='Pending' AND b.bookingStatus<>'Cancelled'", BigDecimal.class),
            "total", count("SELECT COUNT(*) FROM payment"),
            "items", jdbc.queryForList(BOOKING +
                "WHERE c.customerName ILIKE ? OR CAST(b.bookingID AS TEXT) LIKE ? OR CAST(pay.paymentID AS TEXT) LIKE ? " +
                "ORDER BY pay.paymentID DESC", like, numericLike, numericLike)
        );
    }

    @GetMapping("/schedules")
    public List<Map<String, Object>> schedules(@RequestParam(defaultValue = "") String q) {
        String like = "%" + q.trim() + "%";
        return jdbc.queryForList(
            "SELECT sc.*, o.outletName, ROUND(sc.availableSlot::numeric/sc.totalSlot*100) AS percentAvailable " +
                "FROM schedule sc JOIN outlet o ON o.outletID=sc.outletID " +
                "WHERE o.outletName ILIKE ? OR CAST(sc.scheduleDate AS TEXT) LIKE ? ORDER BY sc.scheduleDate DESC, sc.startTime",
            like, like
        );
    }

    @PostMapping("/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createSchedule(@RequestBody Map<String, Object> body) {
        return saveSchedule(0, body);
    }

    @PutMapping("/schedules/{scheduleId}")
    @Transactional
    public Map<String, Object> updateSchedule(@PathVariable String scheduleId, @RequestBody Map<String, Object> body) {
        return saveSchedule(ApiValues.positiveId(scheduleId, "scheduleId"), body);
    }

    @DeleteMapping("/schedules/{scheduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSchedule(@PathVariable String scheduleId) {
        long id = ApiValues.positiveId(scheduleId, "scheduleId");
        try {
            if (jdbc.update("DELETE FROM schedule WHERE scheduleID=?", id) == 0) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Schedule not found.");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "A schedule with bookings cannot be deleted.");
        }
    }

    @GetMapping("/outlets")
    public List<Map<String, Object>> outlets() {
        return jdbc.queryForList("SELECT * FROM outlet ORDER BY outletName");
    }

    @PostMapping("/outlets")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createOutlet(@RequestBody Map<String, Object> body) {
        return saveOutlet(0, body);
    }

    @PutMapping("/outlets/{outletId}")
    public Map<String, Object> updateOutlet(@PathVariable String outletId, @RequestBody Map<String, Object> body) {
        return saveOutlet(ApiValues.positiveId(outletId, "outletId"), body);
    }

    @DeleteMapping("/outlets/{outletId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOutlet(@PathVariable String outletId) {
        long id = ApiValues.positiveId(outletId, "outletId");
        try {
            if (jdbc.update("DELETE FROM outlet WHERE outletID=?", id) == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Outlet not found.");
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "An outlet with schedules cannot be deleted.");
        }
    }

    @GetMapping("/services")
    public List<Map<String, Object>> services() {
        return jdbc.queryForList("SELECT s.*, o.outletName, st.staffName, b.boardingType, b.roomType, " +
            "g.groomingType, g.serviceDetails FROM service s LEFT JOIN outlet o ON o.outletID=s.outletID " +
            "LEFT JOIN staff st ON st.staffID=s.staffID LEFT JOIN boarding b ON b.serviceID=s.serviceID " +
            "LEFT JOIN grooming g ON g.serviceID=s.serviceID ORDER BY s.serviceType, s.price");
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createService(@AuthenticationPrincipal ApiPrincipal principal,
                                              @RequestBody Map<String, Object> body) {
        return saveService(0, principal.id(), body);
    }

    @PutMapping("/services/{serviceId}")
    @Transactional
    public Map<String, Object> updateService(@AuthenticationPrincipal ApiPrincipal principal,
                                              @PathVariable String serviceId, @RequestBody Map<String, Object> body) {
        return saveService(ApiValues.positiveId(serviceId, "serviceId"), principal.id(), body);
    }

    @DeleteMapping("/services/{serviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable String serviceId) {
        long id = ApiValues.positiveId(serviceId, "serviceId");
        try {
            if (jdbc.update("DELETE FROM service WHERE serviceID=?", id) == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Service not found.");
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "A service with bookings cannot be deleted.");
        }
    }

    @GetMapping("/staff-accounts")
    @PreAuthorize("hasRole('STAFF') and principal.accessLevel == 'Admin'")
    public List<Map<String, Object>> staffAccounts() {
        return jdbc.queryForList("SELECT s.staffID, s.position, s.accessLevel, s.staffName, s.staffEmail, " +
            "s.staffPhone, s.supervisorID, sup.staffName AS supervisorName FROM staff s " +
            "LEFT JOIN staff sup ON sup.staffID=s.supervisorID ORDER BY s.staffID");
    }

    @PostMapping("/staff-accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    @PreAuthorize("hasRole('STAFF') and principal.accessLevel == 'Admin'")
    public Map<String, Object> createStaffAccount(@RequestBody Map<String, Object> body) {
        return saveStaffAccount(0, body);
    }

    @PutMapping("/staff-accounts/{staffId}")
    @Transactional
    @PreAuthorize("hasRole('STAFF') and principal.accessLevel == 'Admin'")
    public Map<String, Object> updateStaffAccount(@PathVariable String staffId, @RequestBody Map<String, Object> body) {
        return saveStaffAccount(ApiValues.positiveId(staffId, "staffId"), body);
    }

    @DeleteMapping("/staff-accounts/{staffId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('STAFF') and principal.accessLevel == 'Admin'")
    public void deleteStaffAccount(@AuthenticationPrincipal ApiPrincipal principal, @PathVariable String staffId) {
        long id = ApiValues.positiveId(staffId, "staffId");
        if (id == principal.id()) throw new ApiException(HttpStatus.CONFLICT, "You cannot delete your own account.");
        if (jdbc.update("DELETE FROM staff WHERE staffID=?", id) == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Staff account not found.");
    }

    private Map<String, Object> saveSchedule(long id, Map<String, Object> body) {
        LocalDate date;
        try {
            date = LocalDate.parse(ApiValues.text(body, "scheduleDate"));
        } catch (DateTimeParseException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "scheduleDate must use YYYY-MM-DD.");
        }
        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(ApiValues.text(body, "startTime"));
            end = LocalTime.parse(ApiValues.text(body, "endTime"));
        } catch (DateTimeException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide schedule times in HH:mm or HH:mm:ss format.");
        }
        if (!end.isAfter(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide valid times and ensure endTime follows startTime.");
        }
        int total = ApiValues.integer(body, "totalSlot", 1, 1000);
        long outletId = ApiValues.positiveId(body, "outletID");
        Map<String, Object> outlet = one("SELECT outletID FROM outlet WHERE outletID=?", outletId);
        if (outlet == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Outlet not found.");
        if (id == 0) {
            Long created = jdbc.queryForObject(
                "INSERT INTO schedule (scheduleDate,startTime,endTime,totalSlot,availableSlot,outletID) " +
                    "VALUES (?,?,?,?,?,?) RETURNING scheduleID",
                Long.class, date, java.sql.Time.valueOf(start), java.sql.Time.valueOf(end), total, total, outletId);
            return one("SELECT * FROM schedule WHERE scheduleID=?", created);
        }
        Map<String, Object> old = one("SELECT * FROM schedule WHERE scheduleID=? FOR UPDATE", id);
        if (old == null) throw new ApiException(HttpStatus.NOT_FOUND, "Schedule not found.");
        int booked = ((Number) old.get("totalSlot")).intValue() - ((Number) old.get("availableSlot")).intValue();
        if (total < booked) throw new ApiException(HttpStatus.CONFLICT, "totalSlot cannot be less than the number of booked slots.");
        jdbc.update("UPDATE schedule SET scheduleDate=?,startTime=?,endTime=?,totalSlot=?,availableSlot=?,outletID=? WHERE scheduleID=?",
            date, java.sql.Time.valueOf(start), java.sql.Time.valueOf(end), total, total - booked, outletId, id);
        return one("SELECT * FROM schedule WHERE scheduleID=?", id);
    }

    private Map<String, Object> saveOutlet(long id, Map<String, Object> body) {
        String name = ApiValues.text(body, "outletName");
        String address = ApiValues.text(body, "outletAddress");
        String phone = ApiValues.text(body, "outletPhone");
        String email = ApiValues.text(body, "outletEmail");
        if (name.isBlank() || address.isBlank() || phone.isBlank() || !EMAIL.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide outletName, outletAddress, outletPhone, and a valid outletEmail.");
        }
        if (id == 0) {
            Long created = jdbc.queryForObject("INSERT INTO outlet (outletName,outletAddress,outletPhone,outletEmail) " +
                "VALUES (?,?,?,?) RETURNING outletID", Long.class, name, address, phone, email);
            return one("SELECT * FROM outlet WHERE outletID=?", created);
        }
        if (jdbc.update("UPDATE outlet SET outletName=?,outletAddress=?,outletPhone=?,outletEmail=? WHERE outletID=?",
            name, address, phone, email, id) == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Outlet not found.");
        return one("SELECT * FROM outlet WHERE outletID=?", id);
    }

    private Map<String, Object> saveService(long id, long staffId, Map<String, Object> body) {
        String name = ApiValues.text(body, "serviceName");
        String type = ApiValues.text(body, "serviceType");
        String description = ApiValues.text(body, "serviceDesc");
        BigDecimal price = ApiValues.decimal(body, "price", new BigDecimal("0.01"), new BigDecimal("1000000"));
        String outletText = ApiValues.text(body, "outletID");
        Long outletId = outletText.isBlank() || "0".equals(outletText) ? null : ApiValues.positiveId(body, "outletID");
        if (name.isBlank() || (!"Boarding".equals(type) && !"Grooming".equals(type))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "serviceName and serviceType ('Boarding' or 'Grooming') are required.");
        }
        if (outletId != null && one("SELECT outletID FROM outlet WHERE outletID=?", outletId) == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Outlet not found.");
        }
        if (id == 0) {
            Long created = jdbc.queryForObject(
                "INSERT INTO service (serviceName,serviceType,price,serviceDesc,staffID,outletID) " +
                    "VALUES (?,?,?,?,?,?) RETURNING serviceID",
                Long.class, name, type, price, description, staffId, outletId);
            id = created;
        } else {
            Map<String, Object> existing = one("SELECT serviceType FROM service WHERE serviceID=?", id);
            if (existing == null) throw new ApiException(HttpStatus.NOT_FOUND, "Service not found.");
            if (!type.equals(existing.get("serviceType"))) throw new ApiException(HttpStatus.BAD_REQUEST, "A service's type cannot be changed after creation.");
            jdbc.update("UPDATE service SET serviceName=?,price=?,serviceDesc=?,staffID=?,outletID=? WHERE serviceID=?",
                name, price, description, staffId, outletId, id);
        }
        if ("Boarding".equals(type)) {
            jdbc.update("INSERT INTO boarding (serviceID,boardingType,roomType) VALUES (?,?,?) " +
                    "ON CONFLICT (serviceID) DO UPDATE SET boardingType=EXCLUDED.boardingType,roomType=EXCLUDED.roomType",
                id, defaultText(body, "boardingType", "Standard"), defaultText(body, "roomType", name));
        } else {
            jdbc.update("INSERT INTO grooming (serviceID,groomingType,serviceDetails) VALUES (?,?,?) " +
                    "ON CONFLICT (serviceID) DO UPDATE SET groomingType=EXCLUDED.groomingType,serviceDetails=EXCLUDED.serviceDetails",
                id, defaultText(body, "groomingType", "Basic"), ApiValues.text(body, "serviceDetails"));
        }
        return one("SELECT s.*, b.boardingType, b.roomType, g.groomingType, g.serviceDetails " +
            "FROM service s LEFT JOIN boarding b ON b.serviceID=s.serviceID " +
            "LEFT JOIN grooming g ON g.serviceID=s.serviceID WHERE s.serviceID=?", id);
    }

    private Map<String, Object> saveStaffAccount(long id, Map<String, Object> body) {
        String name = ApiValues.text(body, "staffName");
        String email = ApiValues.text(body, "staffEmail").toLowerCase(Locale.ROOT);
        String phone = ApiValues.text(body, "staffPhone");
        String position = ApiValues.text(body, "position");
        String access = ApiValues.text(body, "accessLevel");
        String password = ApiValues.rawText(body, "password");
        String supervisorText = ApiValues.text(body, "supervisorID");
        Long supervisor = supervisorText.isBlank() || "0".equals(supervisorText) ? null : ApiValues.positiveId(body, "supervisorID");
        if (name.isBlank() || phone.isBlank() || position.isBlank() || !EMAIL.matcher(email).matches() ||
            (!"Admin".equals(access) && !"Staff".equals(access)) || (id == 0 && password.length() < 6) ||
            (!password.isEmpty() && password.length() < 6)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide valid staff details and a password of at least 6 characters for new accounts.");
        }
        if (id > 0 && supervisor != null && supervisor == id) throw new ApiException(HttpStatus.BAD_REQUEST, "A staff member cannot supervise themselves.");
        if (supervisor != null && one("SELECT staffID FROM staff WHERE staffID=?", supervisor) == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Supervisor not found.");
        }
        Integer duplicate = jdbc.queryForObject(
            "SELECT (SELECT COUNT(*) FROM staff WHERE LOWER(staffEmail)=? AND staffID<>?) + " +
                "(SELECT COUNT(*) FROM customer WHERE LOWER(customerEmail)=?)", Integer.class, email, id, email);
        if (duplicate != null && duplicate > 0) throw new ApiException(HttpStatus.CONFLICT, "That email is already in use.");
        if (id == 0) {
            Long created = jdbc.queryForObject(
                "INSERT INTO staff (staffName,staffEmail,staffPhone,position,accessLevel,supervisorID,staffPassword) " +
                    "VALUES (?,?,?,?,?,?,?) RETURNING staffID",
                Long.class, name, email, phone, position, access, supervisor, BCrypt.hashpw(password, BCrypt.gensalt(10)));
            id = created;
        } else {
            if (jdbc.update("UPDATE staff SET staffName=?,staffEmail=?,staffPhone=?,position=?,accessLevel=?,supervisorID=? WHERE staffID=?",
                name, email, phone, position, access, supervisor, id) == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Staff account not found.");
            if (!password.isEmpty()) jdbc.update("UPDATE staff SET staffPassword=? WHERE staffID=?",
                BCrypt.hashpw(password, BCrypt.gensalt(10)), id);
        }
        return one("SELECT staffID,staffName,staffEmail,staffPhone,position,accessLevel,supervisorID FROM staff WHERE staffID=?", id);
    }

    private String defaultText(Map<String, Object> body, String key, String fallback) {
        String value = ApiValues.text(body, key);
        return value.isBlank() ? fallback : value;
    }

    private void cancelBooking(long bookingId, Map<String, Object> booking) {
        String status = (String) booking.get("bookingStatus");
        if ("Cancelled".equals(status) || "Completed".equals(status)) {
            throw new ApiException(HttpStatus.CONFLICT, "This booking can no longer be cancelled.");
        }
        jdbc.update("UPDATE booking SET bookingStatus='Cancelled' WHERE bookingID=?", bookingId);
        jdbc.update("UPDATE payment SET paymentStatus=? WHERE paymentID=?",
            "Paid".equals(booking.get("paymentStatus")) ? "Refund Pending" : "Cancelled", booking.get("paymentID"));
        jdbc.update("UPDATE schedule SET availableSlot=LEAST(totalSlot,availableSlot+1) WHERE scheduleID=?",
            booking.get("scheduleID"));
    }

    private Map<String, Object> customer(long id) {
        return required("SELECT customerID,customerName,customerEmail,customerPhone,customerAddress FROM customer WHERE customerID=?",
            "Customer not found.", id);
    }

    private long count(String sql) {
        Long value = jdbc.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    private Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> required(String sql, String message, Object... args) {
        Map<String, Object> result = one(sql, args);
        if (result == null) throw new ApiException(HttpStatus.NOT_FOUND, message);
        return result;
    }
}
