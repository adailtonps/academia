package com.academia.dto;

import java.math.BigDecimal;

public record EstornoRequestDto(
        BigDecimal value,
        String description
) {
}
