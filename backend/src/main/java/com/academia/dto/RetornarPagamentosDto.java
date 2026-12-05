package com.academia.dto;

import java.util.List;

public record RetornarPagamentosDto(
        List<PagamentoResponseDto> data,
        int totalCount,
        boolean hasMore
) {
}
