package com.airline.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDetailsResponse(
        Long paymentId, Long bookingId, String pnrCode, BigDecimal amount,
        String method, String status, String reference, LocalDateTime paymentDate,
        BigDecimal refundAmount, String refundStatus, String refundReference) {}
