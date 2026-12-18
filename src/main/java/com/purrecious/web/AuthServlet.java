package com.purrecious.web;

import com.purrecious.service.AuthService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** Login, register, logout and the home redirect. */
@WebServlet(urlPatterns = {"", "/login", "/register", "/logout"})
public class AuthServlet extends BaseServlet {
    private final AuthService authService = new AuthService();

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
        Map<String, Object> account = authService.authenticate(email, pass);
        if (account != null && "customer".equals(account.get("role"))) {
            rq.changeSessionId();
            HttpSession s = rq.getSession();
            s.setAttribute("role", "customer");
            s.setAttribute("uid", ((Number) account.get("customerID")).longValue());
            s.setAttribute("name", account.get("customerName"));
            go(rq, rs, "/customer/dashboard");
            return;
        }
        if (account != null && "staff".equals(account.get("role"))) {
            rq.changeSessionId();
            HttpSession s = rq.getSession();
            s.setAttribute("role", "staff");
            s.setAttribute("uid", ((Number) account.get("staffID")).longValue());
            s.setAttribute("name", account.get("staffName"));
            s.setAttribute("access", account.get("accessLevel"));
            s.setAttribute("position", account.get("position"));
            go(rq, rs, "/staff/dashboard");
            return;
        }
        rq.setAttribute("error", "Email or password is incorrect.");
        rq.setAttribute("email", email);
        view(rq, rs, "login");
    }

    private void register(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String name = p(rq, "name"), email = p(rq, "email").toLowerCase(), phone = p(rq, "phone"), pass = rq.getParameter("password") == null ? "" : rq.getParameter("password");
        List<String> errors = authService.register(name, email, phone, pass);
        if (errors.isEmpty()) {
            flash(rq, "Account created! Please log in.");
            go(rq, rs, "/login");
            return;
        }
        rq.setAttribute("errors", errors);
        rq.setAttribute("name", name); rq.setAttribute("email", email); rq.setAttribute("phone", phone);
        view(rq, rs, "register");
    }
}
