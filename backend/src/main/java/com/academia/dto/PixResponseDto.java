package com.academia.dto;

public record PixResponseDto(
        String encodedImage,
        String payload,
        String expirationDate
) {
}
