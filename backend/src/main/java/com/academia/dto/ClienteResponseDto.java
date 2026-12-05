package com.academia.dto;

public record ClienteResponseDto(
        String id,
        String name,
        String email,
        String cpfCnpj
) {
}
