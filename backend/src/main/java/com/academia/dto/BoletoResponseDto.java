package com.academia.dto;

public record BoletoResponseDto(
        String bankSlipUrl,
        String identificationField,
        String nossoNumero
) {
}
