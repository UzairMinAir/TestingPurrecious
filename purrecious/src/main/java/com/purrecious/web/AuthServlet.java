package com.purrecious.web;

import com.purrecious.util.Db;
import org.mindrot.jbcrypt.BCrypt;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** Login, register, logout and the home redirect. */
@WebServlet(urlPatterns = {"", "/login", "/register", "/logout"})
public class AuthServlet extends BaseServlet {

    private String sp(HttpServletRequest rq) { return rq.getServletPath(); }

    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String role = (String) rq.getSession().getAttribute("role");
        switch (sp(rq)) {
            case "/logout":
                rq.getSession().invalidate();
                go(rq, rs, "/login");
                return;
            case "/register":
                if (role != null) { go(rq, rs, "/"); return; }
                view(rq, rs, "register");
                return;
            case "/login":
                if (role != null) { go(rq, rs, "/"); return; }
                view(rq, rs, "login");
                return;
            default:   // "/"  -> go to the right home
                go(rq, rs, "staff".equals(role) ? "/staff/dashboard" : "customer".equals(role) ? "/customer/dashboard" : "/login");
        }
    }

    @Override
    protected void doPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        if (sp(rq).equals("/register")) register(rq, rs); else login(rq, rs);
    }

    private void login(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String email = p(rq, "email").toLowerCase(), pass = rq.getParameter("password") == null ? "" : rq.getParameter("password");
        Map<String, Object> c = Db.one("SELECT * FROM customer WHERE customerEmail = ?", email);
        if (c != null && check(pass, (String) c.get("customerPassword"))) {
            rq.changeSessionId();
            HttpSession s = rq.getSession();
            s.setAttribute("role", "customer");
            s.setAttribute("uid", ((Number) c.get("customerID")).longValue());
            s.setAttribute("name", c.get("customerName"));
            go(rq, rs, "/customer/dashboard");
            return;
        }
        Map<String, Object> st = c != null ? null : Db.one("SELECT * FROM staff WHERE staffEmail = ?", email);
        if (st != null && check(pass, (String) st.get("staffPassword"))) {
            rq.changeSessionId();
            HttpSession s = rq.getSession();
            s.setAttribute("role", "staff");
            s.setAttribute("uid", ((Number) st.get("staffID")).longValue());
            s.setAttribute("name", st.get("staffName"));
            s.setAttribute("access", st.get("accessLevel"));
            s.setAttribute("position", st.get("position"));
            go(rq, rs, "/staff/dashboard");
            return;
        }
        rq.setAttribute("error", "Email or password is incorrect.");
        rq.setAttribute("email", email);
        view(rq, rs, "login");
    }

    private boolean check(String plain, String hash) {
        try { return BCrypt.checkpw(plain, hash); } catch (RuntimeException e) { return false; }
    }

    private void register(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String name = p(rq, "name"), email = p(rq, "email").toLowerCase(), phone = p(rq, "phone"), pass = rq.getParameter("password") == null ? "" : rq.getParameter("password");
        List<String> errors = new ArrayList<>();
        if (name.isEmpty()) errors.add("Please enter your full name.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) errors.add("Please enter a valid email address.");
        if (!phone.matches("^[0-9+\\-\\s]{8,20}$")) errors.add("Please enter a valid phone number, e.g. 012-3456789.");
        if (pass.length() < 6) errors.add("Password must be at least 6 characters.");
        if (errors.isEmpty() && Db.count("SELECT (SELECT COUNT(*) FROM customer WHERE customerEmail = ?) + (SELECT COUNT(*) FROM staff WHERE staffEmail = ?)", email, email) > 0)
            errors.add("That email is already registered. Try logging in instead.");
        if (errors.isEmpty()) {
            Db.insert("INSERT INTO customer (customerName, customerEmail, customerPhone, customerPassword) VALUES (?,?,?,?)",
                      name, email, phone, BCrypt.hashpw(pass, BCrypt.gensalt(10)));
            flash(rq, "Account created! Please log in.");
            go(rq, rs, "/login");
            return;
        }
        rq.setAttribute("errors", errors);
        rq.setAttribute("name", name); rq.setAttribute("email", email); rq.setAttribute("phone", phone);
        view(rq, rs, "register");
    }
}
