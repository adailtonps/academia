package com.academia.dto;

import com.academia.enums.TipoPagamento;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PagamentoWebHookDto {
    @JsonProperty("id")
    private String asaasPaymentId;

    private String customer;
    private String subscription;
    private BigDecimal value;
    private String billingType;
    private String status;
    private String event;
    private LocalDate dueDate;
    private LocalDate paymentDate;
}
