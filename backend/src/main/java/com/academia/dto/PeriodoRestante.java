package com.academia.dto;

public record PeriodoRestante(
        int meses,
        int dias,
        int diasDoCicloAtual,
        int mesesRestantes,
        int diasRestantes,
        int duracaoMeses
) {
}
