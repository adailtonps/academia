package com.academia.repository;

import com.academia.domain.PagamentoAsaas;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PagamentoAsaasRepository extends JpaRepository<PagamentoAsaas, String> {
    Optional<PagamentoAsaas> findByAsaasPaymentId(String id);
}
