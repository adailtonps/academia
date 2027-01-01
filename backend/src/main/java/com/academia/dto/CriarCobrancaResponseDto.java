package com.academia.dto;

import com.academia.enums.AssinaturaCycle;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CriarCobrancaResponseDto(
        String id,
        String customer,
        String billingType,
        BigDecimal value,
        LocalDate dueDate,
        String externalReference,
        String description
) {
}
