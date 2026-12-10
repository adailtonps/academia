package com.academia.domain;

import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusSincronizacaoAsaas;
import com.academia.enums.TipoPagamento;
import com.academia.enums.TipoPlano;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Assinatura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_assinatura")
    private int id;

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "id_plano")
    private Plano plano;

    private BigDecimal valorAssinatura;

    private LocalDate dataInicio;
    private LocalDate dataVencimento;
    private LocalDate dataCancelamento;
    private LocalDateTime dataLimitePagamento;

    @Enumerated(EnumType.STRING)
    private StatusAssinatura statusAssinatura;

    @Enumerated(EnumType.STRING)
    private TipoPagamento tipoPagamento;

    private String descricao;

    @Enumerated(EnumType.STRING)
    private TipoPlano tipoAssinatura;

    @Enumerated(EnumType.STRING)
    private StatusSincronizacaoAsaas statusSincronizacaoAsaas;

    private String asaasSubscriptionId;

}
