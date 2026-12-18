package com.purrecious.web;

import com.purrecious.service.ReceiptService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.Map;

/** Official receipt (customer sees own, staff sees any). */
@WebServlet("/receipt")
public class ReceiptServlet extends BaseServlet {
    private final ReceiptService receiptService = new ReceiptService();

    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String role = (String) rq.getSession().getAttribute("role");
        long id = lng(rq, "booking");
        Map<String, Object> b = receiptService.paidReceipt(id, role, uid(rq));
        if (b == null) {
            flash(rq, "No paid receipt found for that booking.", "error");
            go(rq, rs, "staff".equals(role) ? "/staff/payments" : "/customer/bookings");
            return;
        }
        rq.setAttribute("b", b);
        rq.setAttribute("home", "staff".equals(role) ? "/staff/dashboard" : "/customer/dashboard");
        view(rq, rs, "receipt");
    }
}
