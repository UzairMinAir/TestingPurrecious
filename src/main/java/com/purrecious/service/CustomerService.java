package com.purrecious.service;

import com.purrecious.repository.CustomerRepository;
import org.mindrot.jbcrypt.BCrypt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Customer workflows and validation rules. */
public class CustomerService {
    private static final List<String> PAYMENT_METHODS =
            Arrays.asList("Online Banking", "Debit / Credit Card", "E-Wallet (Touch 'n Go)");
    private final CustomerRepository repository;
    private final BookingService bookingService;

    public CustomerService() {
        this(new CustomerRepository(), new BookingService());
    }

    public CustomerService(CustomerRepository repository, BookingService bookingService) {
        this.repository = repository;
        this.bookingService = bookingService;
    }

    public Map<String, Object> dashboard(long customerId) { return repository.dashboard(customerId); }
    public List<Map<String, Object>> pets(long customerId) { return repository.pets(customerId); }
    public Map<String, Object> pet(long petId, long customerId) { return repository.pet(petId, customerId); }
    public boolean ownsPet(long petId, long customerId) { return repository.ownsPet(petId, customerId); }
    public List<Map<String, Object>> services() { return repository.services(); }
    public List<Map<String, Object>> outlets() { return repository.outlets(); }
    public List<Map<String, Object>> upcomingSchedules() { return repository.upcomingSchedules(); }
    public Map<String, Object> account(long customerId) { return repository.account(customerId); }
    public List<Map<String, Object>> bookingOptionsPets(long customerId) { return repository.bookingOptionsPets(customerId); }
    public long petCount(long customerId) { return repository.petCount(customerId); }
    public List<Map<String, Object>> bookingOptionsServices() { return repository.bookingOptionsServices(); }
    public List<Map<String, Object>> bookingOptionsOutlets() { return repository.bookingOptionsOutlets(); }
    public List<Map<String, Object>> bookingOptionsSchedules() { return repository.bookingOptionsSchedules(); }
    public List<Map<String, Object>> bookings(long customerId) { return repository.bookings(customerId); }
    public Map<String, Object> booking(long bookingId, long customerId) { return repository.booking(bookingId, customerId); }
    public boolean cancelBooking(long bookingId) { return bookingService.cancel(bookingId); }
    public long createBooking(long customerId, long serviceId, long petId, long scheduleId, String checkOut)
            throws BookingService.BookingException {
        return bookingService.create(customerId, serviceId, petId, scheduleId, checkOut);
    }

    public List<String> savePet(long petId, long customerId, String name, String breed, int age, double weight,
                                String vaccination, String notes) {
        List<String> errors = new ArrayList<>();
        if (name.isEmpty()) errors.add("Please enter your cat's name.");
        if (breed.isEmpty()) errors.add("Please enter the breed.");
        if (age < 0 || age > 40) errors.add("Age must be between 0 and 40 years.");
        if (weight <= 0 || weight > 30) errors.add("Weight must be between 0.1 and 30 kg.");
        if (errors.isEmpty()) {
            if (petId > 0) repository.updatePet(petId, customerId, name, breed, age, weight, vaccination, notes);
            else repository.createPet(customerId, name, breed, age, weight, vaccination, notes);
        }
        return errors;
    }

    public List<String> updateAccount(long customerId, String name, String email, String phone, String address,
                                      String newPassword) {
        List<String> errors = new ArrayList<>();
        if (name.isEmpty()) errors.add("Name cannot be empty.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) errors.add("Please enter a valid email.");
        if (!phone.matches("^[0-9+\\-\\s]{8,20}$")) errors.add("Please enter a valid phone number.");
        if (!newPassword.isEmpty() && newPassword.length() < 6)
            errors.add("New password must be at least 6 characters.");
        if (errors.isEmpty() && repository.emailInUse(email, customerId))
            errors.add("That email is used by another account.");
        if (errors.isEmpty()) {
            String hash = newPassword.isEmpty() ? null : BCrypt.hashpw(newPassword, BCrypt.gensalt(10));
            repository.updateAccount(customerId, name, email, phone, address, hash);
        }
        return errors;
    }

    public boolean validPaymentMethod(String method) {
        return PAYMENT_METHODS.contains(method);
    }

    public List<String> paymentMethods() {
        return PAYMENT_METHODS;
    }

    public void completePayment(Map<String, Object> booking, String method) {
        repository.markPaymentPaid(booking.get("paymentID"), method);
        repository.confirmPendingBooking(booking.get("bookingID"));
    }

    public Map<String, Object> invalidPetForm(long petId, String name, String breed, int age, double weight,
                                              String vaccination, String notes) {
        Map<String, Object> pet = new HashMap<>();
        pet.put("petID", petId);
        pet.put("petName", name);
        pet.put("breed", breed);
        pet.put("age", age);
        pet.put("weight", weight);
        pet.put("vaccinationStatus", vaccination);
        pet.put("notes", notes);
        return pet;
    }

    public Map<String, Object> invalidAccountForm(String name, String email, String phone, String address) {
        Map<String, Object> account = new HashMap<>();
        account.put("customerName", name);
        account.put("customerEmail", email);
        account.put("customerPhone", phone);
        account.put("customerAddress", address);
        return account;
    }
}
