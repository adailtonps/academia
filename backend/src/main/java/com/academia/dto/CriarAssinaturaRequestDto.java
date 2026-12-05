package com.academia.dto;

import com.academia.enums.TipoPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CriarAssinaturaRequestDto(
        String customer,
        TipoPagamento billingType,
        BigDecimal value,
        String cycle,
        LocalDate nextDueDate,
        String description
) {
}
