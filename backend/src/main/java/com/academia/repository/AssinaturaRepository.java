package com.academia.repository;

import com.academia.domain.Assinatura;
import com.academia.enums.ProcessoEstorno;
import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusPagamento;
import com.academia.enums.StatusSincronizacaoAsaas;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Integer> {
    boolean existsByUsuario_IdAndStatusAssinatura(Long idUsuario, StatusAssinatura statusAssinatura);
    List<Assinatura> findByStatusAssinaturaAndDataLimitePagamentoBefore(StatusAssinatura statusAssinatura, LocalDateTime  dataLimitePagamento);
    List<Assinatura> findByStatusAssinaturaAndStatusSincronizacaoAsaas(StatusAssinatura statusAssinatura, StatusSincronizacaoAsaas statusSincronizacaoAsaas);
    Assinatura findByAsaasSubscriptionId(String asaasSubscriptionId);
    List<Assinatura> findByStatusAssinaturaAndProcessoEstorno(StatusAssinatura statusAssinatura, ProcessoEstorno estorno);
}
