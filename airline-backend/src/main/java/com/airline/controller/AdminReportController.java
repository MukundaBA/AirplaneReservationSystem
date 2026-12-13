package com.airline.controller;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.airline.service.AdminReportService;
import com.airline.service.AnalyticsWindow;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {
    private static final MediaType CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");
    private final AdminReportService reports;
    public AdminReportController(AdminReportService reports) { this.reports = reports; }

    @GetMapping("/bookings")
    public ResponseEntity<String> bookings(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return csv("booking-summary.csv", reports.bookings(AnalyticsWindow.resolve(period, from, to)));
    }
    @GetMapping("/payments")
    public ResponseEntity<String> payments(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return csv("payment-refund-summary.csv", reports.payments(AnalyticsWindow.resolve(period, from, to)));
    }
    @GetMapping("/flights/manifest")
    public ResponseEntity<String> manifest(@RequestParam(required = false) Long flightId,
            @RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return csv("flight-passenger-manifest.csv", reports.flightManifest(AnalyticsWindow.resolve(period, from, to), flightId));
    }
    @GetMapping("/baggage")
    public ResponseEntity<String> baggage(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return csv("baggage-summary.csv", reports.baggage(AnalyticsWindow.resolve(period, from, to)));
    }
    @GetMapping("/check-ins")
    public ResponseEntity<String> checkIns(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return csv("check-in-summary.csv", reports.checkIns(AnalyticsWindow.resolve(period, from, to)));
    }

    private static ResponseEntity<String> csv(String filename, String content) {
        return ResponseEntity.ok().contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(content);
    }
}
