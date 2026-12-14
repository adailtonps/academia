package com.academia.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name="eventos_webhook_asaas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoWebHookAsaas {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String idEventoAsaas;

    @Column(nullable = false)
    private String tipoEvento;

    @Column(nullable = false)
    private String idPagamentoAsaas;

    @Column(nullable = false)
    private LocalDateTime dataRecebimento;

}
