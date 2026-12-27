package com.academia.dto;

import com.academia.enums.StatusPlano;
import com.academia.enums.TipoPlano;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class
CadastroPlanoDto {
    @NotBlank(message = "Nome do plano obrigatório!")
    private String nome;

    @NotBlank(message = "Descrição do plano obrigatória!")
    private String descricao;

    @NotNull(message = "Valor do plano obrigatório!")
    private BigDecimal valorPlano;

    @NotNull(message = "Tipo do plano obrigatório!")
    private TipoPlano tipoPlano;

    @NotNull(message = "Digite se o plano vai estar ativo ou inativo!")
    private StatusPlano statusPlano;

    @NotNull(message = "Duração do plano em dias obrigatório!")
    private Integer duracaoEmDias;

    @NotNull(message = "Informe se o plano inclui personal!")
    private boolean possuiPersonal;

    @NotNull(message = "Informe a quantidade de cobranças!")
    private Integer quantidadeCobranas;

}
