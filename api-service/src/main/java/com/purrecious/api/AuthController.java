package com.purrecious.api;

import com.purrecious.api.security.ApiPrincipal;
import com.purrecious.api.security.TokenService;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s]{8,20}$");
    private final JdbcTemplate jdbc;
    private final TokenService tokens;

    public AuthController(JdbcTemplate jdbc, TokenService tokens) {
        this.jdbc = jdbc;
        this.tokens = tokens;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, Object> body) {
        String name = ApiValues.text(body, "name");
        String email = ApiValues.text(body, "email").toLowerCase(Locale.ROOT);
        String phone = ApiValues.text(body, "phone");
        String password = ApiValues.rawText(body, "password");
        if (name.isBlank() || !EMAIL.matcher(email).matches() || !PHONE.matcher(phone).matches() || password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                "Provide a name, valid email and phone, and a password of at least 6 characters.");
        }
        Integer duplicate = jdbc.queryForObject(
            "SELECT (SELECT COUNT(*) FROM customer WHERE LOWER(customerEmail) = ?) + " +
                "(SELECT COUNT(*) FROM staff WHERE LOWER(staffEmail) = ?)",
            Integer.class, email, email
        );
        if (duplicate != null && duplicate > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "That email is already registered.");
        }
        Long id = jdbc.queryForObject(
            "INSERT INTO customer (customerName, customerEmail, customerPhone, customerPassword) " +
                "VALUES (?,?,?,?) RETURNING customerID",
            Long.class, name, email, phone, BCrypt.hashpw(password, BCrypt.gensalt(10))
        );
        return tokenResponse(new ApiPrincipal(id, "customer", null), Map.of(
            "id", id, "role", "customer", "name", name, "email", email
        ));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        String email = ApiValues.text(body, "email").toLowerCase(Locale.ROOT);
        String password = ApiValues.rawText(body, "password");
        Map<String, Object> account = jdbc.query(
            "SELECT customerID AS id, customerName AS name, customerEmail AS email, " +
                "customerPassword AS password FROM customer WHERE LOWER(customerEmail) = ?",
            rs -> rs.next() ? row(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password"), "customer", null) : null,
            email
        );
        if (account == null) {
            account = jdbc.query(
                "SELECT staffID AS id, staffName AS name, staffEmail AS email, staffPassword AS password, " +
                    "accessLevel FROM staff WHERE LOWER(staffEmail) = ?",
                rs -> rs.next() ? row(rs.getLong("id"), rs.getString("name"), rs.getString("email"),
                    rs.getString("password"), "staff", rs.getString("accessLevel")) : null,
                email
            );
        }
        if (account == null || !BCrypt.checkpw(password, (String) account.get("password"))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        account.remove("password");
        ApiPrincipal principal = new ApiPrincipal(((Number) account.get("id")).longValue(),
            (String) account.get("role"), (String) account.get("accessLevel"));
        return tokenResponse(principal, account);
    }

    private Map<String, Object> row(long id, String name, String email, String password, String role, String accessLevel) {
        Map<String, Object> account = new java.util.LinkedHashMap<>();
        account.put("id", id);
        account.put("name", name);
        account.put("email", email);
        account.put("password", password);
        account.put("role", role);
        if (accessLevel != null) account.put("accessLevel", accessLevel);
        return account;
    }

    private Map<String, Object> tokenResponse(ApiPrincipal principal, Map<String, Object> account) {
        return Map.of("accessToken", tokens.issue(principal), "tokenType", "Bearer", "expiresIn", 43200, "user", account);
    }
}
