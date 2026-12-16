package com.purrecious.api;

import com.purrecious.api.security.ApiPrincipal;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/customer")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerController {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s]{8,20}$");
    private static final List<String> PAYMENT_METHODS =
        List.of("Online Banking", "Debit / Credit Card", "E-Wallet (Touch 'n Go)");
    private static final String BOOKING =
        "SELECT b.*, p.petName, p.breed, p.customerID, c.customerName, c.customerEmail, " +
            "s.serviceName, s.serviceType, s.price, sc.scheduleDate, sc.startTime, sc.endTime, " +
            "o.outletID, o.outletName, o.outletPhone, pay.paymentStatus, pay.paymentMethod, pay.paymentDate " +
            "FROM booking b JOIN pet p ON b.petID = p.petID JOIN customer c ON p.customerID = c.customerID " +
            "JOIN service s ON b.serviceID = s.serviceID JOIN schedule sc ON b.scheduleID = sc.scheduleID " +
            "JOIN outlet o ON sc.outletID = o.outletID JOIN payment pay ON b.paymentID = pay.paymentID ";
    private final JdbcTemplate jdbc;

    public CustomerController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal ApiPrincipal principal) {
        return customer(principal.id());
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(@AuthenticationPrincipal ApiPrincipal principal) {
        long id = principal.id();
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("pets", count("SELECT COUNT(*) FROM pet WHERE customerID=?", id));
        result.put("activeBookings", count(
            "SELECT COUNT(*) FROM booking b JOIN pet p ON p.petID=b.petID " +
                "WHERE p.customerID=? AND b.bookingStatus IN ('Pending','Confirmed')", id));
        result.put("completedGrooming", count(
            "SELECT COUNT(*) FROM booking b JOIN pet p ON p.petID=b.petID JOIN service s ON s.serviceID=b.serviceID " +
                "WHERE p.customerID=? AND s.serviceType='Grooming' AND b.bookingStatus='Completed'", id));
        result.put("totalSpent", jdbc.queryForObject(
            "SELECT COALESCE(SUM(pay.amount),0) FROM booking b JOIN pet p ON p.petID=b.petID " +
                "JOIN payment pay ON pay.paymentID=b.paymentID WHERE p.customerID=? AND pay.paymentStatus='Paid'",
            BigDecimal.class, id));
        List<Map<String, Object>> next = jdbc.queryForList(
            BOOKING + "WHERE p.customerID=? AND b.bookingStatus IN ('Pending','Confirmed') " +
                "AND b.checkInDate>=? ORDER BY b.checkInDate,sc.startTime LIMIT 1",
            id, LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")));
        result.put("nextBooking", next.isEmpty() ? null : next.get(0));
        return result;
    }

    @GetMapping("/account")
    public Map<String, Object> account(@AuthenticationPrincipal ApiPrincipal principal) {
        return customer(principal.id());
    }

    @PutMapping("/account")
    public Map<String, Object> updateAccount(@AuthenticationPrincipal ApiPrincipal principal,
                                              @RequestBody Map<String, Object> body) {
        String name = ApiValues.text(body, "name");
        String email = ApiValues.text(body, "email").toLowerCase(Locale.ROOT);
        String phone = ApiValues.text(body, "phone");
        String address = ApiValues.text(body, "address");
        String password = ApiValues.rawText(body, "newPassword");
        String currentPassword = ApiValues.rawText(body, "currentPassword");
        if (name.isBlank() || !EMAIL.matcher(email).matches() || !PHONE.matcher(phone).matches() ||
            (!password.isEmpty() && password.length() < 6)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide a name, valid email and phone, and an optional password of at least 6 characters.");
        }
        if (!password.isEmpty()) {
            String storedPassword = jdbc.queryForObject("SELECT customerPassword FROM customer WHERE customerID=?",
                String.class, principal.id());
            if (currentPassword.isEmpty() || !BCrypt.checkpw(currentPassword, storedPassword)) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "currentPassword is required and must be correct to change the password.");
            }
        }
        Integer duplicate = jdbc.queryForObject(
            "SELECT (SELECT COUNT(*) FROM customer WHERE LOWER(customerEmail) = ? AND customerID <> ?) + " +
                "(SELECT COUNT(*) FROM staff WHERE LOWER(staffEmail) = ?)",
            Integer.class, email, principal.id(), email
        );
        if (duplicate != null && duplicate > 0) throw new ApiException(HttpStatus.CONFLICT, "That email is already in use.");
        jdbc.update("UPDATE customer SET customerName=?, customerEmail=?, customerPhone=?, customerAddress=? WHERE customerID=?",
            name, email, phone, address, principal.id());
        if (!password.isEmpty()) {
            jdbc.update("UPDATE customer SET customerPassword=? WHERE customerID=?",
                BCrypt.hashpw(password, BCrypt.gensalt(10)), principal.id());
        }
        return customer(principal.id());
    }

    @GetMapping("/pets")
    public List<Map<String, Object>> pets(@AuthenticationPrincipal ApiPrincipal principal) {
        return jdbc.queryForList(
            "SELECT petID, petName, breed, age, weight, notes, vaccinationStatus, customerID " +
                "FROM pet WHERE customerID=? ORDER BY petID", principal.id()
        );
    }

    @GetMapping("/pets/{petId}")
    public Map<String, Object> pet(@AuthenticationPrincipal ApiPrincipal principal, @PathVariable String petId) {
        return ownedPet(principal.id(), ApiValues.positiveId(petId, "petId"));
    }

    @PostMapping("/pets")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createPet(@AuthenticationPrincipal ApiPrincipal principal,
                                          @RequestBody Map<String, Object> body) {
        String name = ApiValues.text(body, "petName");
        String breed = ApiValues.text(body, "breed");
        int age = ApiValues.integer(body, "age", 0, 40);
        BigDecimal weight = ApiValues.decimal(body, "weight", new BigDecimal("0.1"), new BigDecimal("30"));
        String vaccination = vaccination(body);
        if (name.isBlank() || breed.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "petName and breed are required.");
        Long id = jdbc.queryForObject(
            "INSERT INTO pet (petName, breed, age, weight, vaccinationStatus, notes, customerID) " +
                "VALUES (?,?,?,?,?,?,?) RETURNING petID",
            Long.class, name, breed, age, weight, vaccination, ApiValues.text(body, "notes"), principal.id()
        );
        return ownedPet(principal.id(), id);
    }

    @PutMapping("/pets/{petId}")
    public Map<String, Object> updatePet(@AuthenticationPrincipal ApiPrincipal principal,
                                          @PathVariable String petId, @RequestBody Map<String, Object> body) {
        long id = ApiValues.positiveId(petId, "petId");
        ownedPet(principal.id(), id);
        String name = ApiValues.text(body, "petName");
        String breed = ApiValues.text(body, "breed");
        int age = ApiValues.integer(body, "age", 0, 40);
        BigDecimal weight = ApiValues.decimal(body, "weight", new BigDecimal("0.1"), new BigDecimal("30"));
        String vaccination = vaccination(body);
        if (name.isBlank() || breed.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "petName and breed are required.");
        jdbc.update(
            "UPDATE pet SET petName=?, breed=?, age=?, weight=?, vaccinationStatus=?, notes=? WHERE petID=? AND customerID=?",
            name, breed, age, weight, vaccination, ApiValues.text(body, "notes"), id, principal.id()
        );
        return ownedPet(principal.id(), id);
    }

    @GetMapping("/bookings")
    public List<Map<String, Object>> bookings(@AuthenticationPrincipal ApiPrincipal principal) {
        return jdbc.queryForList(BOOKING + "WHERE p.customerID=? ORDER BY b.bookingDate DESC", principal.id());
    }

    @GetMapping("/bookings/{bookingId}")
    public Map<String, Object> booking(@AuthenticationPrincipal ApiPrincipal principal,
                                       @PathVariable String bookingId) {
        return customerBooking(principal.id(), ApiValues.positiveId(bookingId, "bookingId"));
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createBooking(@AuthenticationPrincipal ApiPrincipal principal,
                                              @RequestBody Map<String, Object> body) {
        long serviceId = ApiValues.positiveId(body, "serviceId");
        long petId = ApiValues.positiveId(body, "petId");
        long scheduleId = ApiValues.positiveId(body, "scheduleId");
        Map<String, Object> service = one(
            "SELECT serviceID, serviceType, price, outletID FROM service WHERE serviceID=?", serviceId);
        Map<String, Object> pet = one(
            "SELECT petID FROM pet WHERE petID=? AND customerID=?", petId, principal.id());
        Map<String, Object> schedule = one(
            "SELECT * FROM schedule WHERE scheduleID=? FOR UPDATE", scheduleId);
        if (service == null || pet == null || schedule == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose an existing service, one of your pets, and a valid schedule.");
        }
        LocalDate checkIn = ((Date) schedule.get("scheduleDate")).toLocalDate();
        if (checkIn.isBefore(LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"))) ||
            ((Number) schedule.get("availableSlot")).intValue() < 1) {
            throw new ApiException(HttpStatus.CONFLICT, "That schedule is in the past or has no available slots.");
        }
        Object serviceOutlet = service.get("outletID");
        if (serviceOutlet != null && ((Number) serviceOutlet).longValue() != ((Number) schedule.get("outletID")).longValue()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The selected service is not offered at that branch.");
        }
        BigDecimal amount = (BigDecimal) service.get("price");
        Date checkOut = null;
        if ("Boarding".equals(service.get("serviceType"))) {
            try {
                LocalDate out = LocalDate.parse(ApiValues.text(body, "checkOutDate"));
                long nights = ChronoUnit.DAYS.between(checkIn, out);
                if (nights < 1) throw new DateTimeException("Checkout must follow check-in.");
                amount = amount.multiply(BigDecimal.valueOf(nights));
                checkOut = Date.valueOf(out);
            } catch (DateTimeException exception) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Boarding checkOutDate must be after check-in (YYYY-MM-DD).");
            }
        }
        Long paymentId = jdbc.queryForObject(
            "INSERT INTO payment (amount, paymentStatus) VALUES (?, 'Pending') RETURNING paymentID",
            Long.class, amount
        );
        Timestamp appointment = Timestamp.valueOf(LocalDateTime.of(checkIn, ((Time) schedule.get("startTime")).toLocalTime()));
        Long bookingId = jdbc.queryForObject(
            "INSERT INTO booking (appointmentDate, checkInDate, checkOutDate, totalAmount, bookingStatus, " +
                "petID, serviceID, paymentID, scheduleID) VALUES (?,?,?,?,'Pending',?,?,?,?) RETURNING bookingID",
            Long.class, appointment, Date.valueOf(checkIn), checkOut, amount, petId, serviceId, paymentId, scheduleId
        );
        jdbc.update("UPDATE schedule SET availableSlot=availableSlot-1 WHERE scheduleID=? AND availableSlot>0", scheduleId);
        return customerBooking(principal.id(), bookingId);
    }

    @PostMapping("/bookings/{bookingId}/payment")
    @Transactional
    public Map<String, Object> pay(@AuthenticationPrincipal ApiPrincipal principal,
                                   @PathVariable String bookingId, @RequestBody Map<String, Object> body) {
        long id = ApiValues.positiveId(bookingId, "bookingId");
        Map<String, Object> booking = required(
            BOOKING + "WHERE b.bookingID=? AND p.customerID=? FOR UPDATE OF b,pay",
            "Booking not found.", id, principal.id());
        String status = booking.get("paymentStatus").toString();
        if ("Paid".equals(status)) throw new ApiException(HttpStatus.CONFLICT, "This booking has already been paid.");
        if ("Cancelled".equals(booking.get("bookingStatus"))) throw new ApiException(HttpStatus.CONFLICT, "This booking has been cancelled.");
        String method = ApiValues.text(body, "paymentMethod");
        if (!PAYMENT_METHODS.contains(method)) throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a supported payment method.");
        jdbc.update("UPDATE payment SET paymentMethod=?, paymentDate=NOW(), paymentStatus='Paid' WHERE paymentID=? AND paymentStatus='Pending'",
            method, booking.get("paymentID"));
        jdbc.update("UPDATE booking SET bookingStatus='Confirmed' WHERE bookingID=? AND bookingStatus='Pending'", id);
        return customerBooking(principal.id(), id);
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    @Transactional
    public Map<String, Object> cancel(@AuthenticationPrincipal ApiPrincipal principal, @PathVariable String bookingId) {
        long id = ApiValues.positiveId(bookingId, "bookingId");
        Map<String, Object> booking = required(
            BOOKING + "WHERE b.bookingID=? AND p.customerID=? FOR UPDATE OF b,pay,sc",
            "Booking not found.", id, principal.id());
        cancelBooking(id, booking);
        return customerBooking(principal.id(), id);
    }

    @GetMapping("/bookings/{bookingId}/receipt")
    public Map<String, Object> receipt(@AuthenticationPrincipal ApiPrincipal principal,
                                       @PathVariable String bookingId) {
        Map<String, Object> booking = customerBooking(principal.id(), ApiValues.positiveId(bookingId, "bookingId"));
        requireReceipt(booking);
        return booking;
    }

    private void cancelBooking(long bookingId, Map<String, Object> booking) {
        String status = (String) booking.get("bookingStatus");
        if ("Cancelled".equals(status) || "Completed".equals(status)) {
            throw new ApiException(HttpStatus.CONFLICT, "This booking can no longer be cancelled.");
        }
        jdbc.update("UPDATE booking SET bookingStatus='Cancelled' WHERE bookingID=?", bookingId);
        String paymentStatus = (String) booking.get("paymentStatus");
        jdbc.update("UPDATE payment SET paymentStatus=? WHERE paymentID=?",
            "Paid".equals(paymentStatus) ? "Refund Pending" : "Cancelled", booking.get("paymentID"));
        jdbc.update("UPDATE schedule SET availableSlot=LEAST(totalSlot, availableSlot+1) WHERE scheduleID=?",
            booking.get("scheduleID"));
    }

    private Map<String, Object> customer(long id) {
        return required("SELECT customerID AS id, customerName AS name, customerEmail AS email, " +
            "customerPhone AS phone, customerAddress AS address FROM customer WHERE customerID=?", "Customer not found.", id);
    }

    private Map<String, Object> ownedPet(long customerId, long petId) {
        return required("SELECT petID, petName, breed, age, weight, notes, vaccinationStatus, customerID " +
            "FROM pet WHERE petID=? AND customerID=?", "Pet not found.", petId, customerId);
    }

    private Map<String, Object> customerBooking(long customerId, long bookingId) {
        return required(BOOKING + "WHERE b.bookingID=? AND p.customerID=?", "Booking not found.", bookingId, customerId);
    }

    private void requireReceipt(Map<String, Object> booking) {
        Object status = booking.get("paymentStatus");
        if (!"Paid".equals(status) && !"Refund Pending".equals(status)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No paid receipt found for that booking.");
        }
    }

    private Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> required(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        if (rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Resource not found.");
        return rows.get(0);
    }

    private Map<String, Object> required(String sql, String notFoundMessage, Object... args) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        if (rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, notFoundMessage);
        return rows.get(0);
    }

    private long count(String sql, Object... args) {
        Long result = jdbc.queryForObject(sql, Long.class, args);
        return result == null ? 0 : result;
    }

    private String vaccination(Map<String, Object> body) {
        String value = ApiValues.text(body, "vaccinationStatus");
        if (value.isBlank()) return "Up to date";
        if ("Overdue".equals(value) || "Up to date".equals(value)) return value;
        throw new ApiException(HttpStatus.BAD_REQUEST, "vaccinationStatus must be 'Up to date' or 'Overdue'.");
    }
}
