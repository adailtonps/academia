package com.academia.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CriarCobrancaRequestDto(
        String customer,
        String billingType,
        BigDecimal value,
        LocalDate dueDate,
        String externalReference,
        String description
) {
}
