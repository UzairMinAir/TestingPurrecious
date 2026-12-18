package com.purrecious.repository;

import com.purrecious.util.Db;

import java.util.Map;

/** Persistence operations for customer and staff authentication. */
public class AuthRepository {
    public Map<String, Object> customerByEmail(String email) {
        return Db.one("SELECT * FROM customer WHERE customerEmail = ?", email);
    }

    public Map<String, Object> staffByEmail(String email) {
        return Db.one("SELECT * FROM staff WHERE staffEmail = ?", email);
    }

    public boolean emailExists(String email) {
        return Db.count("SELECT (SELECT COUNT(*) FROM customer WHERE customerEmail = ?) + " +
                "(SELECT COUNT(*) FROM staff WHERE staffEmail = ?)", email, email) > 0;
    }

    public void createCustomer(String name, String email, String phone, String passwordHash) {
        Db.insert("INSERT INTO customer (customerName, customerEmail, customerPhone, customerPassword) VALUES (?,?,?,?)",
                name, email, phone, passwordHash);
    }
}
