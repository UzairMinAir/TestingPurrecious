package com.purrecious.api;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    private final JdbcTemplate jdbc;

    public CatalogController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/services")
    public List<Map<String, Object>> services() {
        return jdbc.queryForList(
            "SELECT s.serviceID, s.serviceName, s.serviceType, s.price, s.serviceDesc, s.outletID, " +
                "b.boardingType, b.roomType, g.groomingType, g.serviceDetails " +
                "FROM service s LEFT JOIN boarding b ON b.serviceID = s.serviceID " +
                "LEFT JOIN grooming g ON g.serviceID = s.serviceID ORDER BY s.serviceType, s.price"
        );
    }

    @GetMapping("/outlets")
    public List<Map<String, Object>> outlets() {
        return jdbc.queryForList("SELECT outletID, outletName, outletAddress, outletPhone, outletEmail FROM outlet ORDER BY outletName");
    }

    @GetMapping("/schedules")
    public List<Map<String, Object>> schedules(@RequestParam(required = false) String from) {
        LocalDate date;
        try {
            date = from == null || from.isBlank() ? LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")) : LocalDate.parse(from);
        } catch (DateTimeParseException exception) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "from must use YYYY-MM-DD.");
        }
        return jdbc.queryForList(
            "SELECT sc.scheduleID, sc.scheduleDate, sc.startTime, sc.endTime, sc.totalSlot, sc.availableSlot, " +
                "sc.outletID, o.outletName FROM schedule sc JOIN outlet o ON o.outletID = sc.outletID " +
                "WHERE sc.scheduleDate >= ? AND sc.availableSlot > 0 ORDER BY sc.scheduleDate, sc.startTime",
            date
        );
    }
}
