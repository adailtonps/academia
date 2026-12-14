package com.academia.repository;

import com.academia.domain.EventoWebHookAsaas;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface EventoWebHookAsaasRepository extends JpaRepository<EventoWebHookAsaas, Long> {
    @Modifying
    @Query(value = """ 
                  insert into eventos_webhook_asaas 
                   (id_evento_asaas, tipo_evento, id_pagamento_asaas, data_recebimento)
                  values
                    (:idEvento, :tipoEvento, :idPagamento, :dataRecebimento)
                  on conflict (id_evento_asaas) do nothing
                    """, nativeQuery = true)
    int registrarEvento(
            @Param("idEvento")String idEvento,
            @Param("tipoEvento")String tipoEvento,
            @Param("idPagamento")String idPagamento,
            @Param("dataRecebimento")LocalDateTime dataRecebimento
    );

}
