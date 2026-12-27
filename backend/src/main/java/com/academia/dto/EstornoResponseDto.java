package com.academia.dto;

import java.math.BigDecimal;

public record EstornoResponseDto(
        BigDecimal valor,
        String descricao
) {
}
