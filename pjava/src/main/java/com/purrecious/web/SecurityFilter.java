package com.purrecious.web;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Sets UTF-8, creates the CSRF token, checks it on every POST and enforces customer/staff access. */
@WebFilter("/*")
public class SecurityFilter implements Filter {
    private static final SecureRandom RND = new SecureRandom();

    @Override public void init(FilterConfig cfg) {}
    @Override public void destroy() {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest rq = (HttpServletRequest) req;
        HttpServletResponse rs = (HttpServletResponse) res;
        rq.setCharacterEncoding("UTF-8");
        String path = rq.getRequestURI().substring(rq.getContextPath().length());
        if (path.startsWith("/assets/")) { chain.doFilter(req, res); return; }

        HttpSession s = rq.getSession();
        if (s.getAttribute("csrf") == null) {
            byte[] b = new byte[32]; RND.nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            s.setAttribute("csrf", sb.toString());
        }
        if ("POST".equals(rq.getMethod())) {
            String sent = rq.getParameter("csrf"), real = (String) s.getAttribute("csrf");
            if (sent == null || !MessageDigest.isEqual(sent.getBytes(), real.getBytes())) {
                rs.setStatus(403);
                rs.setContentType("text/plain;charset=UTF-8");
                rs.getWriter().write("Your session expired. Please go back, refresh the page and try again.");
                return;
            }
        }
        String role = (String) s.getAttribute("role");
        boolean denied = (path.startsWith("/customer/") && !"customer".equals(role))
                      || (path.startsWith("/staff/") && !"staff".equals(role))
                      || (path.equals("/receipt") && role == null);
        if (denied) { rs.sendRedirect(rq.getContextPath() + "/login"); return; }
        chain.doFilter(req, res);
    }
}
