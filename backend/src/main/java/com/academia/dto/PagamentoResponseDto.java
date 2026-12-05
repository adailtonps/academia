package com.academia.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PagamentoResponseDto(
        String id,
        String customer,
        String subscription,
        BigDecimal value,
        String billingType,
        String status,
        LocalDate dueDate,
        LocalDate paymentDate,
        String invoiceUrl,
        String bankSlipUrl
) {
}
