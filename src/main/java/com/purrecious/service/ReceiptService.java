package com.purrecious.service;

import com.purrecious.repository.BookingRepository;

import java.util.Map;

/** Receipt access and payment eligibility rules. */
public class ReceiptService {
    private final BookingRepository repository;

    public ReceiptService() {
        this(new BookingRepository());
    }

    public ReceiptService(BookingRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> paidReceipt(long bookingId, String role, long userId) {
        Map<String, Object> booking;
        if ("customer".equals(role)) {
            booking = repository.receipt(bookingId, userId);
        } else if ("staff".equals(role)) {
            booking = repository.receipt(bookingId);
        } else {
            return null;
        }

        if (booking == null) return null;
        Object status = booking.get("paymentStatus");
        return "Paid".equals(status) || "Refund Pending".equals(status) ? booking : null;
    }
}
