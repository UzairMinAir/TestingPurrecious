package com.purrecious.service;

import com.purrecious.repository.AuthRepository;
import org.mindrot.jbcrypt.BCrypt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Authentication and registration rules, independent of HTTP/session handling. */
public class AuthService {
    private final AuthRepository repository;

    public AuthService() {
        this(new AuthRepository());
    }

    public AuthService(AuthRepository repository) {
        this.repository = repository;
    }

    /** Returns the matching account row, or null when credentials are invalid. */
    public Map<String, Object> authenticate(String email, String password) {
        Map<String, Object> customer = repository.customerByEmail(email);
        if (customer != null && passwordMatches(password, (String) customer.get("customerPassword"))) {
            customer.put("role", "customer");
            return customer;
        }
        Map<String, Object> staff = customer == null ? repository.staffByEmail(email) : null;
        if (staff != null && passwordMatches(password, (String) staff.get("staffPassword"))) {
            staff.put("role", "staff");
            return staff;
        }
        return null;
    }

    public List<String> register(String name, String email, String phone, String password) {
        List<String> errors = new ArrayList<>();
        if (name.isEmpty()) errors.add("Please enter your full name.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) errors.add("Please enter a valid email address.");
        if (!phone.matches("^[0-9+\\-\\s]{8,20}$")) errors.add("Please enter a valid phone number, e.g. 012-3456789.");
        if (password.length() < 6) errors.add("Password must be at least 6 characters.");
        if (errors.isEmpty() && repository.emailExists(email))
            errors.add("That email is already registered. Try logging in instead.");
        if (errors.isEmpty()) repository.createCustomer(name, email, phone, BCrypt.hashpw(password, BCrypt.gensalt(10)));
        return errors;
    }

    private boolean passwordMatches(String plain, String hash) {
        try {
            return BCrypt.checkpw(plain, hash);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
