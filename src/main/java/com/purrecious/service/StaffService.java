package com.purrecious.service;

import com.purrecious.repository.StaffRepository;
import com.purrecious.util.Db;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Staff workflows, validation, and business rules. */
public class StaffService {
    private static final List<String> STATUSES = Arrays.asList("Pending", "Confirmed", "Completed", "Cancelled");
    private static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final StaffRepository repository;
    private final BookingService bookingService;

    public StaffService() {
        this(new StaffRepository(), new BookingService());
    }

    public StaffService(StaffRepository repository, BookingService bookingService) {
        this.repository = repository;
        this.bookingService = bookingService;
    }

    public static final class Result {
        private final boolean successful;
        private final String message;

        private Result(boolean successful, String message) {
            this.successful = successful;
            this.message = message;
        }

        public static Result success(String message) { return new Result(true, message); }
        public static Result failure(String message) { return new Result(false, message); }
        public boolean isSuccessful() { return successful; }
        public String message() { return message; }
    }

    public Map<String, Object> dashboard() { return repository.dashboardCounts(); }
    public Map<String, Object> customer(long id) { return repository.customer(id); }
    public List<Map<String, Object>> customers(String query) { return repository.customers(query); }
    public Map<String, Object> pet(long id) { return repository.pet(id); }
    public List<Map<String, Object>> pets(String query) { return repository.pets(query); }
    public List<Map<String, Object>> bookings(String query, String status) { return repository.bookings(query, status, STATUSES); }
    public Map<String, Object> paymentSummary() { return repository.paymentSummary(); }
    public List<Map<String, Object>> payments(String query) { return repository.payments(query); }
    public Map<String, Object> schedule(long id) { return repository.schedule(id); }
    public List<Map<String, Object>> scheduleOutlets() { return repository.scheduleOutlets(); }
    public List<Map<String, Object>> schedules(String query) { return repository.schedules(query); }
    public boolean outletExists(long id) { return repository.outletExists(id); }
    public Map<String, Object> outlet(long id) { return repository.outlet(id); }
    public List<Map<String, Object>> outlets() { return repository.outlets(); }
    public Map<String, Object> serviceForm(long id) { return repository.serviceForm(id); }
    public List<Map<String, Object>> services() { return repository.services(); }
    public Map<String, Object> staffAccount(long id) { return repository.staffAccount(id); }
    public List<Map<String, Object>> staffNames() { return repository.staffNames(); }
    public List<Map<String, Object>> staffAccounts() { return repository.staffAccounts(); }

    public Result updateCustomer(long id, String name, String email, String phone, String address, String password) {
        if (name.isEmpty() || !email.matches(EMAIL) || phone.isEmpty())
            return Result.failure("Name, a valid email and phone are required.");
        if (repository.customerEmailInUse(email, id))
            return Result.failure("That email is already in use.");
        if (!password.isEmpty() && password.length() < 6)
            return Result.failure("New password must be at least 6 characters.");

        String passwordHash = password.isEmpty() ? null : BCrypt.hashpw(password, BCrypt.gensalt(10));
        repository.updateCustomer(id, name, email, phone, address, passwordHash);
        return Result.success("Customer record updated.");
    }

    public Result updatePet(long id, String name, String breed, int age, double weight, String vaccination, String notes) {
        if (name.isEmpty() || breed.isEmpty() || age < 0 || weight <= 0)
            return Result.failure("Please fill in name, breed, a valid age and weight.");
        String status = "Overdue".equals(vaccination) ? "Overdue" : "Up to date";
        repository.updatePet(id, name, breed, age, weight, status, notes);
        return Result.success("Pet record updated.");
    }

    public Result updateBookingStatus(long bookingId, String status, long staffId) {
        Map<String, Object> booking = repository.bookingStatus(bookingId);
        if (booking == null || !STATUSES.contains(status))
            return Result.failure("Invalid request.");
        String currentStatus = (String) booking.get("bookingStatus");
        if (currentStatus.equals(status))
            return Result.failure("Status is already " + status + ".");
        if ("Cancelled".equals(status)) {
            return bookingService.cancel(bookingId)
                    ? Result.success("BK" + bookingId + " cancelled and slot released.")
                    : Result.failure("That booking cannot be cancelled.");
        }
        if ("Cancelled".equals(currentStatus))
            return Result.failure("Cancelled bookings cannot be reopened. Ask the customer to book again.");
        repository.updateBookingStatus(bookingId, status, staffId);
        return Result.success("BK" + bookingId + " marked " + status + ".");
    }

    public Result deleteSchedule(long id) {
        try {
            repository.deleteSchedule(id);
            return Result.success("Schedule deleted.");
        } catch (Db.DbException e) {
            return Result.failure("This schedule already has bookings and cannot be deleted. Set its slots to 0 instead.");
        }
    }

    public Result saveSchedule(long id, String date, String start, String end, int total, long outletId) {
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}") || !start.matches("\\d{2}:\\d{2}:\\d{2}") ||
                !end.matches("\\d{2}:\\d{2}:\\d{2}") || total < 1 || !repository.outletExists(outletId))
            return Result.failure("Please complete all fields (slots must be at least 1).");
        if (end.compareTo(start) <= 0)
            return Result.failure("End time must be after start time.");

        if (id > 0) {
            Map<String, Object> old = repository.schedule(id);
            if (old == null) return Result.failure("Schedule not found.");
            int booked = ((Number) old.get("totalSlot")).intValue() - ((Number) old.get("availableSlot")).intValue();
            if (total < booked)
                return Result.failure(booked + " slots are already booked, so total slots can't go below " + booked + ".");
            repository.updateSchedule(id, date, start, end, total, total - booked, outletId);
            return Result.success("Schedule updated.");
        }

        repository.createSchedule(date, start, end, total, outletId);
        return Result.success("Schedule created.");
    }

    public Result deleteOutlet(long id) {
        try {
            repository.deleteOutlet(id);
            return Result.success("Outlet deleted.");
        } catch (Db.DbException e) {
            return Result.failure("This outlet has schedules with bookings and cannot be deleted.");
        }
    }

    public Result saveOutlet(long id, String name, String address, String phone, String email) {
        if (name.isEmpty() || address.isEmpty() || phone.isEmpty() || !email.matches(EMAIL))
            return Result.failure("Please fill in every field with a valid email.");
        repository.saveOutlet(id, name, address, phone, email);
        return Result.success(id > 0 ? "Outlet updated." : "Outlet created.");
    }

    public Result deleteService(long id) {
        try {
            repository.deleteService(id);
            return Result.success("Service deleted.");
        } catch (Db.DbException e) {
            return Result.failure("This service has bookings and cannot be deleted.");
        }
    }

    public Result saveService(long id, String type, String name, double price, String description, long staffId,
                              long outletId, String boardingType, String roomType, String groomingType, String details) {
        if (name.isEmpty() || price <= 0)
            return Result.failure("Please enter a service name and a price above 0.");
        String selectedType = "Grooming".equals(type) ? "Grooming" : "Boarding";
        Object outletValue = outletId > 0 ? outletId : null;

        try (Connection connection = Db.get()) {
            connection.setAutoCommit(false);
            try {
                if (id > 0) {
                    Map<String, Object> existing = repository.serviceType(connection, id);
                    if (existing == null) {
                        connection.rollback();
                        return Result.failure("Service not found.");
                    }
                    selectedType = (String) existing.get("serviceType");
                    repository.updateService(connection, id, name, price, description, staffId, outletValue);
                } else {
                    id = repository.insertService(connection, name, selectedType, price, description, staffId, outletValue);
                }

                if ("Boarding".equals(selectedType)) {
                    repository.saveBoardingDetails(connection, id,
                            boardingType.isEmpty() ? "Standard" : boardingType,
                            roomType.isEmpty() ? name : roomType);
                } else {
                    repository.saveGroomingDetails(connection, id,
                            groomingType.isEmpty() ? "Basic" : groomingType, details);
                }
                connection.commit();
                return Result.success("Service saved.");
            } catch (RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new Db.DbException(e);
        }
    }

    public Result deleteStaffAccount(long id, long currentStaffId) {
        if (id == currentStaffId) return Result.failure("You can't delete your own account.");
        try {
            repository.deleteStaff(id);
            return Result.success("Staff account deleted.");
        } catch (Db.DbException e) {
            return Result.failure("Could not delete that account.");
        }
    }

    public Result saveStaffAccount(long id, String name, String email, String phone, String position, String access,
                                   long supervisorId, String password) {
        if (name.isEmpty() || phone.isEmpty() || position.isEmpty() || !email.matches(EMAIL))
            return Result.failure("Please fill in name, position, phone and a valid email.");
        if (id == 0 && password.length() < 6)
            return Result.failure("Password must be at least 6 characters.");
        if (!password.isEmpty() && password.length() < 6)
            return Result.failure("New password must be at least 6 characters.");
        if (supervisorId > 0 && supervisorId == id)
            return Result.failure("A staff member cannot supervise themselves.");
        if (repository.staffEmailInUse(email, id))
            return Result.failure("That email is already in use.");

        String normalizedAccess = "Admin".equals(access) ? "Admin" : "Staff";
        Object supervisor = supervisorId > 0 ? supervisorId : null;
        String passwordHash = password.isEmpty() ? null : BCrypt.hashpw(password, BCrypt.gensalt(10));
        repository.saveStaff(id, name, email, phone, position, normalizedAccess, supervisor, passwordHash);
        return Result.success(id > 0 ? "Staff account updated." : "Staff account created.");
    }

    private void rollback(Connection connection, RuntimeException error) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            error.addSuppressed(rollbackError);
        }
    }
}
