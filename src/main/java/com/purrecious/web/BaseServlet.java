package com.purrecious.web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Helpers shared by all controllers. */
public abstract class BaseServlet extends HttpServlet {

    protected void view(HttpServletRequest rq, HttpServletResponse rs, String name) throws ServletException, IOException {
        rq.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(rq, rs);
    }

    protected void go(HttpServletRequest rq, HttpServletResponse rs, String path) throws IOException {
        rs.sendRedirect(rq.getContextPath() + path);
    }

    protected void flash(HttpServletRequest rq, String msg)               { flash(rq, msg, "success"); }
    protected void flash(HttpServletRequest rq, String msg, String type)  { rq.getSession().setAttribute("flash", new String[]{msg, type}); }

    protected String p(HttpServletRequest rq, String name) {
        String v = rq.getParameter(name);
        return v == null ? "" : v.trim();
    }
    protected long lng(HttpServletRequest rq, String name) {
        try { return Long.parseLong(p(rq, name)); } catch (NumberFormatException e) { return 0; }
    }
    protected int num(HttpServletRequest rq, String name) {
        try { return Integer.parseInt(p(rq, name)); } catch (NumberFormatException e) { return 0; }
    }
    protected double dbl(HttpServletRequest rq, String name) {
        try { return Double.parseDouble(p(rq, name)); } catch (NumberFormatException e) { return 0; }
    }
    protected long uid(HttpServletRequest rq)      { return (Long) rq.getSession().getAttribute("uid"); }
    protected boolean isAdmin(HttpServletRequest rq) { return "Admin".equals(rq.getSession().getAttribute("access")); }
    protected String path(HttpServletRequest rq) { String s = rq.getPathInfo(); return s == null ? "" : s; }

    /** "09:00" -> "09:00:00" so MySQL TIME accepts it. */
    protected String time(String t) { return t.matches("\\d{2}:\\d{2}") ? t + ":00" : t; }
}
