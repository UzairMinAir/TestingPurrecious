package com.purrecious.web;

import com.purrecious.service.StaffService;
import com.purrecious.service.StaffService.Result;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** HTTP controller for staff pages. */
@WebServlet("/staff/*")
public class StaffServlet extends BaseServlet {
    private static final List<String> STATUSES = Arrays.asList("Pending", "Confirmed", "Completed", "Cancelled");
    private final StaffService staffService = new StaffService();

    @Override
    protected void doGet(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String requestPath = path(rq);
        if (requestPath.equals("/staff-accounts") && !adminOk(rq, rs)) return;
        switch (requestPath) {
            case "/dashboard":      dashboard(rq, rs); break;
            case "/customers":      customers(rq, rs, false); break;
            case "/pets":           pets(rq, rs, false); break;
            case "/bookings":       bookings(rq, rs, false); break;
            case "/payments":       payments(rq, rs); break;
            case "/schedules":      schedules(rq, rs, false); break;
            case "/outlets":        outlets(rq, rs, false); break;
            case "/services":       services(rq, rs, false); break;
            case "/staff-accounts": staffAccounts(rq, rs, false); break;
            default: rs.sendError(404);
        }
    }

    @Override
    protected void doPost(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String requestPath = path(rq);
        if (requestPath.equals("/staff-accounts") && !adminOk(rq, rs)) return;
        switch (requestPath) {
            case "/customers":      customers(rq, rs, true); break;
            case "/pets":           pets(rq, rs, true); break;
            case "/bookings":       bookings(rq, rs, true); break;
            case "/schedules":      schedules(rq, rs, true); break;
            case "/outlets":        outlets(rq, rs, true); break;
            case "/services":       services(rq, rs, true); break;
            case "/staff-accounts": staffAccounts(rq, rs, true); break;
            default: rs.sendError(404);
        }
    }

    private boolean adminOk(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        if (isAdmin(rq)) return true;
        flash(rq, "Only an Admin can open that page.", "error");
        go(rq, rs, "/staff/dashboard");
        return false;
    }

    private void flashResult(HttpServletRequest rq, Result result) {
        flash(rq, result.message(), result.isSuccessful() ? "success" : "error");
    }

    private String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private void dashboard(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        Map<String, Object> values = staffService.dashboard();
        for (Map.Entry<String, Object> entry : values.entrySet()) rq.setAttribute(entry.getKey(), entry.getValue());
        view(rq, rs, "staff/dashboard");
    }

    private void customers(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post && edit > 0) {
            String name = p(rq, "name"), email = p(rq, "email").toLowerCase(), phone = p(rq, "phone");
            String address = p(rq, "address");
            String password = rq.getParameter("new_password") == null ? "" : rq.getParameter("new_password");
            Result result = staffService.updateCustomer(edit, name, email, phone, address, password);
            flashResult(rq, result);
            go(rq, rs, result.isSuccessful() ? "/staff/customers" : "/staff/customers?edit=" + edit);
            return;
        }

        String query = p(rq, "q");
        rq.setAttribute("q", query);
        rq.setAttribute("c", edit > 0 ? staffService.customer(edit) : null);
        rq.setAttribute("rows", staffService.customers(query));
        view(rq, rs, "staff/customers");
    }

    private void pets(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long viewId = lng(rq, "view"), edit = lng(rq, "edit");
        long id = viewId > 0 ? viewId : edit;
        if (post && edit > 0) {
            Result result = staffService.updatePet(edit, p(rq, "petName"), p(rq, "breed"), num(rq, "age"),
                    dbl(rq, "weight"), p(rq, "vaccinationStatus"), p(rq, "notes"));
            flashResult(rq, result);
            go(rq, rs, result.isSuccessful() ? "/staff/pets" : "/staff/pets?edit=" + edit);
            return;
        }

        String query = p(rq, "q");
        rq.setAttribute("q", query);
        rq.setAttribute("readonly", viewId > 0);
        rq.setAttribute("p", id > 0 ? staffService.pet(id) : null);
        rq.setAttribute("rows", staffService.pets(query));
        view(rq, rs, "staff/pets");
    }

    private void bookings(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        String query = p(rq, "q"), status = p(rq, "status");
        if (post) {
            Result result = staffService.updateBookingStatus(lng(rq, "booking_id"), p(rq, "newStatus"), uid(rq));
            flashResult(rq, result);
            go(rq, rs, "/staff/bookings?q=" + enc(query) + "&status=" + enc(status));
            return;
        }

        rq.setAttribute("q", query);
        rq.setAttribute("status", status);
        rq.setAttribute("statuses", STATUSES);
        rq.setAttribute("rows", staffService.bookings(query, status));
        view(rq, rs, "staff/bookings");
    }

    private void payments(HttpServletRequest rq, HttpServletResponse rs) throws ServletException, IOException {
        String query = p(rq, "q");
        Map<String, Object> summary = staffService.paymentSummary();
        rq.setAttribute("q", query);
        for (Map.Entry<String, Object> entry : summary.entrySet()) rq.setAttribute(entry.getKey(), entry.getValue());
        rq.setAttribute("rows", staffService.payments(query));
        view(rq, rs, "staff/payments");
    }

    private void schedules(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            if ("delete".equals(p(rq, "action"))) {
                flashResult(rq, staffService.deleteSchedule(lng(rq, "id")));
                go(rq, rs, "/staff/schedules");
                return;
            }

            long id = lng(rq, "id");
            String start = time(p(rq, "startTime")), end = time(p(rq, "endTime"));
            Result result = staffService.saveSchedule(id, p(rq, "scheduleDate"), start, end,
                    num(rq, "totalSlot"), lng(rq, "outletID"));
            flashResult(rq, result);
            String back = "/staff/schedules?" + (id > 0 ? "edit=" + id : "new=1");
            go(rq, rs, result.isSuccessful() ? "/staff/schedules" : back);
            return;
        }

        String query = p(rq, "q");
        rq.setAttribute("q", query);
        rq.setAttribute("s", edit > 0 ? staffService.schedule(edit) : null);
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("outlets", staffService.scheduleOutlets());
        rq.setAttribute("rows", staffService.schedules(query));
        view(rq, rs, "staff/schedules");
    }

    private void outlets(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            if ("delete".equals(p(rq, "action"))) {
                flashResult(rq, staffService.deleteOutlet(lng(rq, "id")));
                go(rq, rs, "/staff/outlets");
                return;
            }

            long id = lng(rq, "id");
            Result result = staffService.saveOutlet(id, p(rq, "outletName"), p(rq, "outletAddress"),
                    p(rq, "outletPhone"), p(rq, "outletEmail"));
            flashResult(rq, result);
            go(rq, rs, result.isSuccessful() ? "/staff/outlets" :
                    "/staff/outlets?" + (id > 0 ? "edit=" + id : "new=1"));
            return;
        }

        rq.setAttribute("o", edit > 0 ? staffService.outlet(edit) : null);
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("rows", staffService.outlets());
        view(rq, rs, "staff/outlets");
    }

    private void services(HttpServletRequest rq, HttpServletResponse rs, boolean post) throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            if ("delete".equals(p(rq, "action"))) {
                flashResult(rq, staffService.deleteService(lng(rq, "id")));
                go(rq, rs, "/staff/services");
                return;
            }

            long id = lng(rq, "id");
            String boardingType = p(rq, "boardingType"), roomType = p(rq, "roomType");
            Result result = staffService.saveService(id, p(rq, "serviceType"), p(rq, "serviceName"),
                    dbl(rq, "price"), p(rq, "serviceDesc"), uid(rq), lng(rq, "outletID"),
                    boardingType, roomType, p(rq, "groomingType"), p(rq, "serviceDetails"));
            flashResult(rq, result);
            go(rq, rs, result.isSuccessful() ? "/staff/services" :
                    "/staff/services?" + (id > 0 ? "edit=" + id : "new=1"));
            return;
        }

        Map<String, Object> service = edit > 0 ? staffService.serviceForm(edit) : null;
        rq.setAttribute("s", service);
        rq.setAttribute("curType", service != null ? service.get("serviceType") : "Boarding");
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("outlets", staffService.scheduleOutlets());
        rq.setAttribute("rows", staffService.services());
        view(rq, rs, "staff/services");
    }

    private void staffAccounts(HttpServletRequest rq, HttpServletResponse rs, boolean post)
            throws ServletException, IOException {
        long edit = lng(rq, "edit");
        if (post) {
            long id = lng(rq, "id");
            if ("delete".equals(p(rq, "action"))) {
                flashResult(rq, staffService.deleteStaffAccount(id, uid(rq)));
                go(rq, rs, "/staff/staff-accounts");
                return;
            }

            String password = rq.getParameter("password") == null ? "" : rq.getParameter("password");
            Result result = staffService.saveStaffAccount(id, p(rq, "staffName"),
                    p(rq, "staffEmail").toLowerCase(), p(rq, "staffPhone"), p(rq, "position"),
                    p(rq, "accessLevel"), lng(rq, "supervisorID"), password);
            flashResult(rq, result);
            go(rq, rs, result.isSuccessful() ? "/staff/staff-accounts" :
                    "/staff/staff-accounts?" + (id > 0 ? "edit=" + id : "new=1"));
            return;
        }

        rq.setAttribute("s", edit > 0 ? staffService.staffAccount(edit) : null);
        rq.setAttribute("showForm", rq.getParameter("new") != null || edit > 0);
        rq.setAttribute("all", staffService.staffNames());
        rq.setAttribute("rows", staffService.staffAccounts());
        view(rq, rs, "staff/staff-accounts");
    }
}
