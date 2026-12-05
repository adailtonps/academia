package com.academia.dto;

public record CriarClienteAsaasRequestDto(
        String name,
        String email,
        String cpfCnpj
) {
}
