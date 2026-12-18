package com.purrecious.web;

import com.purrecious.util.Json;
import com.purrecious.service.BookingService;
import com.purrecious.service.CustomerService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** All /customer/* pages. */
@WebServlet("/customer/*")
public class CustomerServlet extends BaseServlet {
    private final CustomerService customerService = new CustomerService();

    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        switch (path(rq)) {
            case "/dashboard": dashboard(rq, rs); break;
            case "/pets":      rq.setAttribute("pets", customerService.pets(uid(rq))); view(rq, rs, "customer/pets"); break;
            case "/pet-form":  petFormGet(rq, rs); break;
            case "/services":  services(rq, rs); break;
            case "/account":   rq.setAttribute("c", customerService.account(uid(rq))); view(rq, rs, "customer/account"); break;
            case "/book":      bookForm(rq, rs, null); break;
            case "/payment":   payment(rq, rs, false); break;
            case "/bookings":  rq.setAttribute("rows", customerService.bookings(uid(rq))); view(rq, rs, "customer/bookings"); break;
            case "/booking":   bookingView(rq, rs, false); break;
            default: rs.sendError(404);
        }
    }

    @Override
    protected void doPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        switch (path(rq)) {
            case "/pet-form": petFormPost(rq, rs); break;
            case "/account":  accountPost(rq, rs); break;
            case "/book":     bookPost(rq, rs); break;
            case "/payment":  payment(rq, rs, true); break;
            case "/booking":  bookingView(rq, rs, true); break;
            default: rs.sendError(404);
        }
    }

    // ------------------------------------------------------------------ dashboard
    private void dashboard(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        Map<String, Object> dashboard = customerService.dashboard(uid(rq));
        for (Map.Entry<String, Object> entry : dashboard.entrySet()) rq.setAttribute(entry.getKey(), entry.getValue());
        view(rq, rs, "customer/dashboard");
    }

    // ------------------------------------------------------------------ pets
    private void petFormGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = lng(rq, "id");
        Map<String, Object> pet = id > 0 ? customerService.pet(id, uid(rq)) : null;
        if (id > 0 && pet == null) { flash(rq, "Cat not found.", "error"); go(rq, rs, "/customer/pets"); return; }
        rq.setAttribute("pet", pet);
        view(rq, rs, "customer/pet-form");
    }

    private void petFormPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = lng(rq, "id"), cid = uid(rq);
        String name = p(rq, "petName"), breed = p(rq, "breed"), notes = p(rq, "notes");
        String vacc = "Overdue".equals(p(rq, "vaccinationStatus")) ? "Overdue" : "Up to date";
        int age = num(rq, "age"); double w = dbl(rq, "weight");
        if (id > 0 && !customerService.ownsPet(id, cid)) { go(rq, rs, "/customer/pets"); return; }
        List<String> errors = customerService.savePet(id, cid, name, breed, age, w, vacc, notes);
        if (errors.isEmpty()) {
            if (id > 0)
                flash(rq, "Cat details updated.");
            else
                flash(rq, name + " was added to your cats.");
            go(rq, rs, "/customer/pets");
            return;
        }
        Map<String, Object> pet = customerService.invalidPetForm(id, name, breed, age, w, vacc, notes);
        rq.setAttribute("pet", pet); rq.setAttribute("errors", errors);
        view(rq, rs, "customer/pet-form");
    }

    // ------------------------------------------------------------------ services + account
    private void services(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        rq.setAttribute("services", customerService.services());
        rq.setAttribute("outlets", customerService.outlets());
        rq.setAttribute("schedules", customerService.upcomingSchedules());
        view(rq, rs, "customer/services");
    }

    private void accountPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long id = uid(rq);
        String name = p(rq, "name"), email = p(rq, "email").toLowerCase(), phone = p(rq, "phone"), addr = p(rq, "address"), pw = rq.getParameter("new_password") == null ? "" : rq.getParameter("new_password");
        List<String> errors = customerService.updateAccount(id, name, email, phone, addr, pw);
        if (errors.isEmpty()) {
            rq.getSession().setAttribute("name", name);
            flash(rq, "Account details updated.");
            go(rq, rs, "/customer/account");
            return;
        }
        Map<String, Object> c = customerService.invalidAccountForm(name, email, phone, addr);
        rq.setAttribute("c", c); rq.setAttribute("errors", errors);
        view(rq, rs, "customer/account");
    }

    // ------------------------------------------------------------------ booking wizard
    private void bookForm(HttpServletRequest rq, HttpServletResponse rs, String error) throws ServletException, IOException {
        rq.setAttribute("petsJson", Json.of(customerService.bookingOptionsPets(uid(rq))));
        rq.setAttribute("hasPets", customerService.petCount(uid(rq)) > 0);
        rq.setAttribute("servicesJson", Json.of(customerService.bookingOptionsServices()));
        rq.setAttribute("outletsJson", Json.of(customerService.bookingOptionsOutlets()));
        rq.setAttribute("schedulesJson", Json.of(customerService.bookingOptionsSchedules()));
        rq.setAttribute("preService", lng(rq, "service"));
        rq.setAttribute("prePet", lng(rq, "pet"));
        rq.setAttribute("error", error);
        view(rq, rs, "customer/book");
    }

    private void bookPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        long sid = lng(rq, "service_id"), pid = lng(rq, "pet_id"), schid = lng(rq, "schedule_id"), cid = uid(rq);
        String out = p(rq, "check_out");
        try {
            long bookingId = customerService.createBooking(cid, sid, pid, schid, out);
            go(rq, rs, "/customer/payment?id=" + bookingId);
        } catch (BookingService.BookingException e) {
            bookForm(rq, rs, e.getMessage());
        }
    }

    // ------------------------------------------------------------------ payment
    private void payment(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        Map<String, Object> b = customerService.booking(lng(rq, "id"), uid(rq));
        if (b == null) { flash(rq, "Booking not found.", "error"); go(rq, rs, "/customer/bookings"); return; }
        if ("Paid".equals(b.get("paymentStatus"))) { go(rq, rs, "/receipt?booking=" + b.get("bookingID")); return; }
        if ("Cancelled".equals(b.get("bookingStatus"))) { flash(rq, "This booking was cancelled.", "error"); go(rq, rs, "/customer/bookings"); return; }
        if (post) {
            String m = p(rq, "method");
            if (customerService.validPaymentMethod(m)) {
                // Payment gateway is simulated for this assignment: a real gateway would be called here.
                customerService.completePayment(b, m);
                flash(rq, "Payment successful. Your booking is confirmed!");
                go(rq, rs, "/receipt?booking=" + b.get("bookingID"));
                return;
            }
            rq.setAttribute("error", "Please select a payment method.");
        }
        rq.setAttribute("b", b); rq.setAttribute("methods", customerService.paymentMethods());
        view(rq, rs, "customer/payment");
    }

    // ------------------------------------------------------------------ booking detail / cancel
    private void bookingView(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        Map<String, Object> b = customerService.booking(lng(rq, "id"), uid(rq));
        if (b == null) { flash(rq, "Booking not found.", "error"); go(rq, rs, "/customer/bookings"); return; }
        if (post && "cancel".equals(p(rq, "action"))) {
            String st = (String) b.get("bookingStatus");
            if (("Pending".equals(st) || "Confirmed".equals(st)) && customerService.cancelBooking(((Number) b.get("bookingID")).longValue()))
                flash(rq, "Booking cancelled." + ("Paid".equals(b.get("paymentStatus")) ? " Our staff will contact you about your refund." : ""));
            else flash(rq, "This booking can no longer be cancelled.", "error");
            go(rq, rs, "/customer/booking?id=" + b.get("bookingID"));
            return;
        }
        rq.setAttribute("b", b);
        view(rq, rs, "customer/booking");
    }
}
