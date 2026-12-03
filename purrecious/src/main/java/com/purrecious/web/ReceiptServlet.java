package com.purrecious.web;

import com.purrecious.util.Db;
import com.purrecious.util.Sql;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.Map;

/** Official receipt (customer sees own, staff sees any). */
@WebServlet("/receipt")
public class ReceiptServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String role = (String) rq.getSession().getAttribute("role");
        long id = lng(rq, "booking");
        Map<String, Object> b = "customer".equals(role)
            ? Db.one(Sql.BOOKING + "WHERE b.bookingID = ? AND p.customerID = ?", id, uid(rq))
            : Db.one(Sql.BOOKING + "WHERE b.bookingID = ?", id);
        if (b == null || !("Paid".equals(b.get("paymentStatus")) || "Refund Pending".equals(b.get("paymentStatus")))) {
            flash(rq, "No paid receipt found for that booking.", "error");
            go(rq, rs, "staff".equals(role) ? "/staff/payments" : "/customer/bookings");
            return;
        }
        rq.setAttribute("b", b);
        rq.setAttribute("home", "staff".equals(role) ? "/staff/dashboard" : "/customer/dashboard");
        view(rq, rs, "receipt");
    }
}
