package com.academia.dto;

import java.time.LocalDate;

public record WebHookAsaasDto(
        String id,
        String event,
        LocalDate dateCreated,
        PagamentoWebHookDto payment
) {
}
