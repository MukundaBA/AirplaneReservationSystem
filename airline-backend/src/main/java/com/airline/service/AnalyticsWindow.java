package com.airline.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record AnalyticsWindow(String period, LocalDate fromDate, LocalDate toDate) {
    public LocalDateTime from() { return fromDate.atStartOfDay(); }
    public LocalDateTime toExclusive() { return toDate.plusDays(1).atStartOfDay(); }

    public static AnalyticsWindow resolve(String requestedPeriod, LocalDate requestedFrom, LocalDate requestedTo) {
        LocalDate today = LocalDate.now();
        String period = requestedPeriod == null ? "last30days" : requestedPeriod.trim().toLowerCase(Locale.ROOT);
        LocalDate from;
        LocalDate to = today;
        switch (period) {
            case "today" -> from = today;
            case "last7days" -> from = today.minusDays(6);
            case "last30days" -> from = today.minusDays(29);
            case "last12months" -> from = today.minusMonths(11).withDayOfMonth(1);
            case "custom" -> {
                if (requestedFrom == null || requestedTo == null)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Custom analytics ranges require from and to dates.");
                from = requestedFrom;
                to = requestedTo;
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported analytics period.");
        }
        if (requestedFrom != null && period.equals("custom")) from = requestedFrom;
        if (requestedTo != null && period.equals("custom")) to = requestedTo;
        if (from.isAfter(to)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The from date must not be after the to date.");
        return new AnalyticsWindow(period, from, to);
    }
}
