package com.airline.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminBookingResponse(
        Long bookingId,
        String pnrCode,
        LocalDateTime bookingDate,
        String bookingStatus,
        BigDecimal totalAmount,
        AdminCustomerResponse ownerUser,
        String completionState) {
}
