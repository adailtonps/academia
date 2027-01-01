package com.academia.repository;

import com.academia.domain.Assinatura;
import com.academia.domain.PagamentoAsaas;
import com.academia.enums.StatusPagamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PagamentoAsaasRepository extends JpaRepository<PagamentoAsaas, String> {
    Optional<PagamentoAsaas> findByAsaasPaymentId(String id);
    boolean existsByAssinaturaAndStatusPagamento(Assinatura assinatura, StatusPagamento statusPagamento);
    boolean existsByAsaasPaymentId(String id);
    Optional<PagamentoAsaas> findFirstByAssinaturaOrderByIdDesc(Assinatura assinatura);
}
