package com.academia.dto;

import com.academia.enums.AssinaturaCycle;
import com.academia.enums.TipoPagamento;
import com.academia.enums.TipoPlano;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CriarAssinaturaResponseDto(
        String id,
        String customer,
        TipoPagamento billingType,
        BigDecimal value,
        AssinaturaCycle cycle,
        LocalDate nextDueDate,
        String description
) {
}
